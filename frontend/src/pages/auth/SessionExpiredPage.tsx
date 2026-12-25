import { useNavigate } from 'react-router-dom';
import { ClockAlert, LogIn } from 'lucide-react';
import { Button } from '@/components/common/Button';
import { useAuth } from '@/hooks/useAuth';

export function SessionExpiredPage() {
  const { clearSessionExpired } = useAuth();
  const navigate = useNavigate();

  const handleGoToLogin = () => {
    clearSessionExpired();
    navigate('/login', { replace: true });
  };

  return (
    <div className="flex min-h-screen items-center justify-center bg-background px-4 py-12">
      <div className="w-full max-w-md rounded-2xl border border-border bg-surface p-8 text-center shadow-sm">
        <div className="mx-auto flex h-14 w-14 items-center justify-center rounded-full bg-warning-bg text-warning">
          <ClockAlert className="h-7 w-7" />
        </div>
        <p className="mt-4 text-xs font-bold uppercase tracking-widest text-warning">
          Phiên làm việc hết hạn
        </p>
        <h1 className="mt-1 text-xl font-bold text-heading">Phiên đăng nhập đã hết hạn</h1>
        <p className="mt-2 text-sm text-body">
          Phiên đăng nhập của bạn đã hết hạn vì lý do bảo mật. Vui lòng đăng nhập lại để tiếp tục sử
          dụng hệ thống BlueMoon.
        </p>

        <div className="mt-6">
          <Button onClick={handleGoToLogin} className="w-full" size="lg">
            <LogIn className="h-4 w-4" />
            Đăng nhập lại
          </Button>
        </div>
      </div>
    </div>
  );
}
