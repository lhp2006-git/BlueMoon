import { useState } from 'react';
import { Link } from 'react-router-dom';
import { KeyRound, LogOut, Menu, UserCircle2 } from 'lucide-react';
import { useAuth } from '@/hooks/useAuth';
import { useToast } from '@/hooks/useToast';
import { Button } from '@/components/common/Button';
import { ConfirmDialog } from '@/components/common/ConfirmDialog';

interface TopbarProps {
  onMenuClick: () => void;
}

export function Topbar({ onMenuClick }: TopbarProps) {
  const { user, logout } = useAuth();
  const { showToast } = useToast();
  const [confirmLogout, setConfirmLogout] = useState(false);
  const [isLoggingOut, setIsLoggingOut] = useState(false);

  const primaryRole = user?.roles[0] ?? user?.buildingRoles[0]?.roleCode ?? 'USER';

  const handleConfirmLogout = async () => {
    setIsLoggingOut(true);
    try {
      await logout();
      showToast({ tone: 'info', title: 'Đã đăng xuất khỏi hệ thống' });
    } finally {
      setIsLoggingOut(false);
      setConfirmLogout(false);
    }
  };

  return (
    <>
      <header className="sticky top-0 z-20 flex h-16 items-center justify-between border-b border-border bg-surface px-4 sm:px-6">
        <div className="flex items-center gap-3">
          <button
            type="button"
            onClick={onMenuClick}
            className="rounded-lg p-2 text-body transition-colors hover:bg-surface-muted hover:text-heading lg:hidden"
            aria-label="Mở menu điều hướng"
          >
            <Menu className="h-5 w-5" />
          </button>
          <div className="flex items-center gap-2.5">
            <span className="h-2.5 w-2.5 rounded-full bg-primary" />
            <span className="text-sm font-semibold text-heading sm:text-base">
              Hệ thống Quản lý Chung cư BlueMoon
            </span>
          </div>
        </div>

        <div className="flex items-center gap-2 sm:gap-3">
          {user && (
            <Link
              to="/profile"
              className="hidden items-center gap-2.5 rounded-lg px-2 py-1 transition-colors hover:bg-surface-muted sm:flex"
              title="Xem thông tin tài khoản"
            >
              <UserCircle2 className="h-8 w-8 text-primary" />
              <div className="text-right leading-tight">
                <p className="text-sm font-semibold text-heading">{user.fullName}</p>
                <p className="text-xs text-muted">
                  {user.email} ·{' '}
                  <span className="rounded bg-primary-light px-1.5 py-0.5 font-semibold text-primary">
                    {primaryRole}
                  </span>
                </p>
              </div>
            </Link>
          )}
          <Link to="/change-password" title="Đổi mật khẩu">
            <Button variant="ghost" size="sm">
              <KeyRound className="h-4 w-4" />
              <span className="hidden md:inline">Đổi mật khẩu</span>
            </Button>
          </Link>
          <Button variant="outline" size="sm" onClick={() => setConfirmLogout(true)}>
            <LogOut className="h-4 w-4" />
            <span className="hidden sm:inline">Đăng xuất</span>
          </Button>
        </div>
      </header>

      <ConfirmDialog
        isOpen={confirmLogout}
        title="Xác nhận đăng xuất"
        description="Bạn có chắc chắn muốn kết thúc phiên làm việc hiện tại không?"
        confirmLabel="Đăng xuất"
        variant="danger"
        isLoading={isLoggingOut}
        onConfirm={() => void handleConfirmLogout()}
        onCancel={() => setConfirmLogout(false)}
      />
    </>
  );
}
