import { useCallback, useEffect, useState } from 'react';
import { Lock, Plus, ShieldPlus, Unlock, X } from 'lucide-react';
import { PageHeader } from '@/components/common/PageHeader';
import { Button } from '@/components/common/Button';
import { ErrorState } from '@/components/common/ErrorState';
import { StatusBadge } from '@/components/common/StatusBadge';
import { ConfirmDialog } from '@/components/common/ConfirmDialog';
import { DataTable, type TableColumn } from '@/components/tables/DataTable';
import { INPUT_CLASS } from '@/components/forms/FormField';
import { userAdminService } from '@/services/userAdminService';
import { buildingService } from '@/services/buildingService';
import { ApiClientError } from '@/services/apiClient';
import { useToast } from '@/hooks/useToast';
import type { AdminUser, Building, RoleCode } from '@/types/domain';
import { formatDate } from '@/utils/format';

export function UsersPage() {
  const { showToast } = useToast();
  const [users, setUsers] = useState<AdminUser[]>([]);
  const [buildings, setBuildings] = useState<Building[]>([]);
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(1);
  const [totalElements, setTotalElements] = useState(0);
  const [isLoading, setIsLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [targetUser, setTargetUser] = useState<AdminUser | null>(null);
  const [isMutating, setIsMutating] = useState(false);

  // Create user modal state
  const [isCreateOpen, setIsCreateOpen] = useState(false);
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [fullName, setFullName] = useState('');
  const [phone, setPhone] = useState('');

  // Assign role modal state
  const [roleTarget, setRoleTarget] = useState<AdminUser | null>(null);
  const [selectedRole, setSelectedRole] = useState<RoleCode>('MANAGER');
  const [selectedBuildingId, setSelectedBuildingId] = useState<string>('');

  const loadUsers = useCallback(async (targetPage: number) => {
    setIsLoading(true);
    setError(null);
    try {
      const res = await userAdminService.list({ page: targetPage, size: 10 });
      setUsers(res.content);
      setPage(res.page);
      setTotalPages(res.totalPages);
      setTotalElements(res.totalElements);
    } catch (err) {
      setError(err instanceof ApiClientError ? err.message : 'Không thể tải danh sách tài khoản');
    } finally {
      setIsLoading(false);
    }
  }, []);

  useEffect(() => {
    void loadUsers(0);
    buildingService
      .list({ page: 0, size: 100 })
      .then((res) => setBuildings(res.content))
      .catch(() => setBuildings([]));
  }, [loadUsers]);

  const handleConfirmToggleLock = async () => {
    if (!targetUser) {
      return;
    }
    setIsMutating(true);
    try {
      const isLocked = targetUser.status === 'LOCKED';
      if (isLocked) {
        await userAdminService.unlock(targetUser.userId);
        showToast({
          tone: 'success',
          title: 'Đã mở khóa tài khoản',
          description: targetUser.email,
        });
      } else {
        await userAdminService.lock(targetUser.userId);
        showToast({
          tone: 'warning',
          title: 'Đã khóa tài khoản',
          description: targetUser.email,
        });
      }
      setTargetUser(null);
      await loadUsers(page);
    } catch (err) {
      showToast({
        tone: 'error',
        title: 'Thao tác thất bại',
        description: err instanceof ApiClientError ? err.message : 'Vui lòng thử lại',
      });
    } finally {
      setIsMutating(false);
    }
  };

  const handleCreateUser = async (event: React.FormEvent) => {
    event.preventDefault();
    if (!email.trim() || !password.trim() || !fullName.trim()) {
      showToast({
        tone: 'error',
        title: 'Thiếu thông tin bắt buộc',
        description: 'Vui lòng nhập đầy đủ Email, Mật khẩu (>= 8 ký tự) và Họ tên.',
      });
      return;
    }
    setIsMutating(true);
    try {
      const created = await userAdminService.create({
        email: email.trim(),
        password,
        fullName: fullName.trim(),
        phone: phone.trim() || null,
      });
      showToast({
        tone: 'success',
        title: 'Đã tạo tài khoản',
        description: created.email,
      });
      setEmail('');
      setPassword('');
      setFullName('');
      setPhone('');
      setIsCreateOpen(false);
      await loadUsers(0);
    } catch (err) {
      showToast({
        tone: 'error',
        title: 'Không thể tạo tài khoản',
        description: err instanceof ApiClientError ? err.message : 'Vui lòng kiểm tra lại dữ liệu.',
      });
    } finally {
      setIsMutating(false);
    }
  };

  const handleAssignRole = async (event: React.FormEvent) => {
    event.preventDefault();
    if (!roleTarget) {
      return;
    }
    setIsMutating(true);
    try {
      await userAdminService.assignRole(roleTarget.userId, selectedRole);
      if (
        (selectedRole === 'MANAGER' || selectedRole === 'ACCOUNTANT') &&
        selectedBuildingId !== ''
      ) {
        await userAdminService.assignBuildingRole(roleTarget.userId, {
          buildingId: Number(selectedBuildingId),
          roleCode: selectedRole,
        });
      }
      showToast({
        tone: 'success',
        title: 'Đã phân quyền tài khoản',
        description: `${roleTarget.email} → ${selectedRole}`,
      });
      setRoleTarget(null);
      setSelectedBuildingId('');
    } catch (err) {
      showToast({
        tone: 'error',
        title: 'Phân quyền thất bại',
        description: err instanceof ApiClientError ? err.message : 'Vui lòng thử lại.',
      });
    } finally {
      setIsMutating(false);
    }
  };

  const columns: TableColumn<AdminUser>[] = [
    {
      key: 'name',
      header: 'Họ và tên',
      render: (u) => <span className="font-semibold text-heading">{u.fullName}</span>,
    },
    { key: 'email', header: 'Email', render: (u) => u.email },
    { key: 'phone', header: 'Số điện thoại', render: (u) => u.phone ?? '—' },
    { key: 'status', header: 'Trạng thái', render: (u) => <StatusBadge label={u.status} /> },
    { key: 'createdAt', header: 'Ngày tạo', render: (u) => formatDate(u.createdAt) },
    {
      key: 'actions',
      header: 'Thao tác',
      render: (u) => (
        <div className="flex flex-wrap items-center gap-2">
          <Button
            size="sm"
            variant="outline"
            onClick={() => {
              setRoleTarget(u);
              setSelectedRole('MANAGER');
              setSelectedBuildingId('');
            }}
          >
            <ShieldPlus className="h-3.5 w-3.5" />
            Phân quyền
          </Button>
          {u.status === 'LOCKED' ? (
            <Button size="sm" variant="outline" onClick={() => setTargetUser(u)}>
              <Unlock className="h-3.5 w-3.5" />
              Mở khóa
            </Button>
          ) : (
            <Button size="sm" variant="outline" onClick={() => setTargetUser(u)}>
              <Lock className="h-3.5 w-3.5" />
              Khóa
            </Button>
          )}
        </div>
      ),
    },
  ];

  return (
    <div>
      <PageHeader
        title="Tài khoản và Phân quyền"
        description="Quản trị tài khoản đăng nhập và phân quyền toàn hệ thống (chỉ dành cho ADMIN)."
        actions={
          <Button onClick={() => setIsCreateOpen(true)}>
            <Plus className="h-4 w-4" />
            Tạo tài khoản nhân viên
          </Button>
        }
      />

      {error ? (
        <ErrorState message={error} onRetry={() => void loadUsers(page)} />
      ) : (
        <DataTable
          columns={columns}
          data={users}
          rowKey={(u) => u.userId}
          isLoading={isLoading}
          page={page}
          totalPages={totalPages}
          totalElements={totalElements}
          onPageChange={(next) => void loadUsers(next)}
          emptyMessage="Chưa có tài khoản nào."
        />
      )}

      {isCreateOpen && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-heading/45 p-4 backdrop-blur-[1px]">
          <div className="w-full max-w-md rounded-2xl border border-border bg-surface p-6 shadow-xl">
            <div className="mb-4 flex items-center justify-between border-b border-border pb-3">
              <h2 className="text-lg font-semibold text-heading">Tạo tài khoản mới</h2>
              <button
                type="button"
                onClick={() => setIsCreateOpen(false)}
                className="rounded-lg p-1 text-muted transition-colors hover:bg-surface-muted hover:text-heading"
              >
                <X className="h-5 w-5" />
              </button>
            </div>
            <form onSubmit={(e) => void handleCreateUser(e)} className="space-y-4">
              <div>
                <label className="mb-1 block text-sm font-medium text-heading">Họ và tên *</label>
                <input
                  type="text"
                  required
                  value={fullName}
                  onChange={(e) => setFullName(e.target.value)}
                  className={INPUT_CLASS}
                  placeholder="Nguyễn Văn Quản Lý"
                />
              </div>
              <div>
                <label className="mb-1 block text-sm font-medium text-heading">Email *</label>
                <input
                  type="email"
                  required
                  value={email}
                  onChange={(e) => setEmail(e.target.value)}
                  className={INPUT_CLASS}
                  placeholder="manager@bluemoon.vn"
                />
              </div>
              <div>
                <label className="mb-1 block text-sm font-medium text-heading">Mật khẩu * (tối thiểu 8 ký tự)</label>
                <input
                  type="password"
                  required
                  minLength={8}
                  value={password}
                  onChange={(e) => setPassword(e.target.value)}
                  className={INPUT_CLASS}
                />
              </div>
              <div>
                <label className="mb-1 block text-sm font-medium text-heading">Số điện thoại</label>
                <input
                  type="text"
                  value={phone}
                  onChange={(e) => setPhone(e.target.value)}
                  className={INPUT_CLASS}
                  placeholder="0901234567"
                />
              </div>
              <div className="flex justify-end gap-2 pt-2">
                <Button type="button" variant="outline" onClick={() => setIsCreateOpen(false)}>
                  Hủy
                </Button>
                <Button type="submit" isLoading={isMutating}>
                  Tạo tài khoản
                </Button>
              </div>
            </form>
          </div>
        </div>
      )}

      {roleTarget && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-heading/45 p-4 backdrop-blur-[1px]">
          <div className="w-full max-w-md rounded-2xl border border-border bg-surface p-6 shadow-xl">
            <div className="mb-4 flex items-center justify-between border-b border-border pb-3">
              <h2 className="text-lg font-semibold text-heading">Phân quyền tài khoản</h2>
              <button
                type="button"
                onClick={() => setRoleTarget(null)}
                className="rounded-lg p-1 text-muted transition-colors hover:bg-surface-muted hover:text-heading"
              >
                <X className="h-5 w-5" />
              </button>
            </div>
            <p className="mb-4 text-sm text-body">
              Tài khoản: <span className="font-semibold text-heading">{roleTarget.email}</span>
            </p>
            <form onSubmit={(e) => void handleAssignRole(e)} className="space-y-4">
              <div>
                <label className="mb-1 block text-sm font-medium text-heading">Vai trò hệ thống</label>
                <select
                  value={selectedRole}
                  onChange={(e) => setSelectedRole(e.target.value as RoleCode)}
                  className={INPUT_CLASS}
                >
                  <option value="ADMIN">ADMIN (Quản trị viên)</option>
                  <option value="MANAGER">MANAGER (Ban quản lý)</option>
                  <option value="ACCOUNTANT">ACCOUNTANT (Kế toán)</option>
                  <option value="RESIDENT">RESIDENT (Cư dân)</option>
                </select>
              </div>
              {(selectedRole === 'MANAGER' || selectedRole === 'ACCOUNTANT') && (
                <div>
                  <label className="mb-1 block text-sm font-medium text-heading">
                    Phân công tòa nhà (tùy chọn)
                  </label>
                  <select
                    value={selectedBuildingId}
                    onChange={(e) => setSelectedBuildingId(e.target.value)}
                    className={INPUT_CLASS}
                  >
                    <option value="">-- Chưa chọn tòa nhà --</option>
                    {buildings.map((b) => (
                      <option key={b.buildingId} value={b.buildingId}>
                        {b.buildingCode} - {b.buildingName}
                      </option>
                    ))}
                  </select>
                </div>
              )}
              <div className="flex justify-end gap-2 pt-2">
                <Button type="button" variant="outline" onClick={() => setRoleTarget(null)}>
                  Hủy
                </Button>
                <Button type="submit" isLoading={isMutating}>
                  Lưu phân quyền
                </Button>
              </div>
            </form>
          </div>
        </div>
      )}

      <ConfirmDialog
        isOpen={targetUser !== null}
        title={targetUser?.status === 'LOCKED' ? 'Mở khóa tài khoản?' : 'Khóa tài khoản?'}
        description={
          targetUser?.status === 'LOCKED'
            ? `Cho phép tài khoản ${targetUser.email} đăng nhập lại vào hệ thống.`
            : `Tài khoản ${targetUser?.email ?? ''} sẽ bị chặn đăng nhập cho đến khi được mở khóa.`
        }
        confirmLabel={targetUser?.status === 'LOCKED' ? 'Mở khóa' : 'Khóa tài khoản'}
        variant={targetUser?.status === 'LOCKED' ? 'primary' : 'danger'}
        isLoading={isMutating}
        onConfirm={() => void handleConfirmToggleLock()}
        onCancel={() => setTargetUser(null)}
      />
    </div>
  );
}
