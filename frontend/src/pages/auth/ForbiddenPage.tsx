import { Link } from 'react-router-dom';
import { ArrowLeft, ShieldAlert } from 'lucide-react';
import { Button } from '@/components/common/Button';
import { StatusBadge } from '@/components/common/StatusBadge';
import { useAuth } from '@/hooks/useAuth';

export function ForbiddenPage() {
  const { user } = useAuth();

  return (
    <div className="flex min-h-[70vh] items-center justify-center px-4 py-12">
      <div className="w-full max-w-md rounded-2xl border border-border bg-surface p-8 text-center shadow-sm">
        <div className="mx-auto flex h-14 w-14 items-center justify-center rounded-full bg-error-bg text-error">
          <ShieldAlert className="h-7 w-7" />
        </div>
        <p className="mt-4 text-xs font-bold uppercase tracking-widest text-error">Lỗi 403</p>
        <h1 className="mt-1 text-xl font-bold text-heading">Không có quyền truy cập</h1>
        <p className="mt-2 text-sm text-body">
          Tài khoản của bạn không được phân quyền để truy cập trang hoặc chức năng này.
        </p>

        {user && (
          <div className="mt-4 flex flex-wrap items-center justify-center gap-1.5">
            {user.roles.map((role) => (
              <StatusBadge key={role} label={role} tone="neutral" />
            ))}
          </div>
        )}

        <div className="mt-6 flex justify-center gap-2">
          <Link to="/dashboard">
            <Button>
              <ArrowLeft className="h-4 w-4" />
              Về trang tổng quan
            </Button>
          </Link>
        </div>
      </div>
    </div>
  );
}
