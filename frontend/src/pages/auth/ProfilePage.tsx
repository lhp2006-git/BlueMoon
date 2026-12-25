import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { Building2, KeyRound, Mail, Phone, RefreshCw, Shield, UserCircle2 } from 'lucide-react';
import { PageHeader } from '@/components/common/PageHeader';
import { Button } from '@/components/common/Button';
import { StatusBadge } from '@/components/common/StatusBadge';
import { LoadingState } from '@/components/common/LoadingState';
import { ErrorState } from '@/components/common/ErrorState';
import { useAuth } from '@/hooks/useAuth';
import { useToast } from '@/hooks/useToast';
import { ApiClientError } from '@/services/apiClient';

export function ProfilePage() {
  const { user, refreshProfile } = useAuth();
  const { showToast } = useToast();
  const [isRefreshing, setIsRefreshing] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const loadLatestProfile = useCallback(
    async (notify: boolean) => {
      setIsRefreshing(true);
      setError(null);
      try {
        await refreshProfile();
        if (notify) {
          showToast({ tone: 'success', title: 'Đã đồng bộ thông tin tài khoản từ máy chủ' });
        }
      } catch (err) {
        setError(
          err instanceof ApiClientError
            ? err.message
            : 'Không thể tải thông tin tài khoản từ máy chủ'
        );
      } finally {
        setIsRefreshing(false);
      }
    },
    [refreshProfile, showToast]
  );

  useEffect(() => {
    void loadLatestProfile(false);
  }, [loadLatestProfile]);

  if (isRefreshing && !user) {
    return <LoadingState title="Đang tải hồ sơ tài khoản..." />;
  }

  if (error && !user) {
    return <ErrorState message={error} onRetry={() => void loadLatestProfile(false)} />;
  }

  return (
    <div>
      <PageHeader
        title="Thông tin tài khoản"
        description="Hồ sơ cá nhân và quyền hạn được đồng bộ trực tiếp từ hệ thống xác thực BlueMoon."
        actions={
          <>
            <Button
              variant="outline"
              size="sm"
              isLoading={isRefreshing}
              onClick={() => void loadLatestProfile(true)}
            >
              <RefreshCw className="h-4 w-4" />
              Đồng bộ
            </Button>
            <Link to="/change-password">
              <Button size="sm">
                <KeyRound className="h-4 w-4" />
                Đổi mật khẩu
              </Button>
            </Link>
          </>
        }
      />

      {error && (
        <div className="mb-4">
          <ErrorState message={error} onRetry={() => void loadLatestProfile(false)} />
        </div>
      )}

      {user && (
        <div className="grid grid-cols-1 gap-6 lg:grid-cols-3">
          <section className="rounded-xl border border-border bg-surface p-6 shadow-xs lg:col-span-2">
            <div className="flex flex-col items-start gap-4 border-b border-border pb-5 sm:flex-row sm:items-center">
              <div className="flex h-16 w-16 items-center justify-center rounded-full bg-primary-light text-primary">
                <UserCircle2 className="h-10 w-10" />
              </div>
              <div className="min-w-0 flex-1">
                <div className="flex flex-wrap items-center gap-2">
                  <h2 className="text-lg font-bold text-heading">{user.fullName}</h2>
                  <StatusBadge label={user.status} />
                </div>
                <p className="mt-1 text-sm text-muted">ID tài khoản: #{user.userId}</p>
              </div>
            </div>

            <dl className="mt-5 grid grid-cols-1 gap-4 sm:grid-cols-2">
              <div className="rounded-lg bg-surface-muted p-4">
                <dt className="flex items-center gap-1.5 text-xs font-medium text-muted">
                  <Mail className="h-3.5 w-3.5" />
                  Email đăng nhập
                </dt>
                <dd className="mt-1 text-sm font-semibold text-heading">{user.email}</dd>
              </div>

              <div className="rounded-lg bg-surface-muted p-4">
                <dt className="flex items-center gap-1.5 text-xs font-medium text-muted">
                  <Phone className="h-3.5 w-3.5" />
                  Số điện thoại
                </dt>
                <dd className="mt-1 text-sm font-semibold text-heading">
                  {user.phone ?? 'Chưa cập nhật'}
                </dd>
              </div>
            </dl>
          </section>

          <section className="rounded-xl border border-border bg-surface p-6 shadow-xs">
            <div className="flex items-center gap-2">
              <Shield className="h-5 w-5 text-primary" />
              <h2 className="text-base font-semibold text-heading">Phân quyền hệ thống</h2>
            </div>

            <div className="mt-4">
              <p className="text-xs font-medium uppercase tracking-wide text-muted">
                Vai trò toàn hệ thống
              </p>
              <div className="mt-2 flex flex-wrap gap-2">
                {user.roles.length > 0 ? (
                  user.roles.map((role) => <StatusBadge key={role} label={role} tone="info" />)
                ) : (
                  <span className="text-xs text-muted">Không có vai trò toàn cục</span>
                )}
              </div>
            </div>

            <div className="mt-5 border-t border-border pt-4">
              <p className="flex items-center gap-1.5 text-xs font-medium uppercase tracking-wide text-muted">
                <Building2 className="h-3.5 w-3.5" />
                Phân công theo tòa nhà
              </p>
              <div className="mt-2 space-y-2">
                {user.buildingRoles.length > 0 ? (
                  user.buildingRoles.map((br) => (
                    <div
                      key={`${br.buildingId}-${br.roleCode}`}
                      className="flex items-center justify-between rounded-lg border border-border px-3 py-2 text-xs"
                    >
                      <span className="font-medium text-heading">{br.buildingCode}</span>
                      <StatusBadge label={br.roleCode} tone="info" />
                    </div>
                  ))
                ) : (
                  <span className="text-xs text-muted">Chưa có phân công riêng theo tòa nhà</span>
                )}
              </div>
            </div>
          </section>
        </div>
      )}
    </div>
  );
}
