import { useState } from 'react';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { z } from 'zod';
import { Navigate, useLocation, useNavigate } from 'react-router-dom';
import { Building2, Lock, Mail, ShieldCheck, Sparkles } from 'lucide-react';
import { useAuth } from '@/hooks/useAuth';
import { ApiClientError } from '@/services/apiClient';
import { Button } from '@/components/common/Button';
import { Alert } from '@/components/common/Alert';
import { FormField, INPUT_CLASS } from '@/components/forms/FormField';
import logoUrl from '@/assets/bluemoon-logo.svg';

const loginSchema = z.object({
  email: z.string().trim().email('Email không hợp lệ'),
  password: z.string().min(6, 'Mật khẩu tối thiểu 6 ký tự'),
});

type LoginFormValues = z.infer<typeof loginSchema>;

export function LoginPage() {
  const { login, isAuthenticated } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const [serverError, setServerError] = useState<string | null>(null);
  const [bgFailed, setBgFailed] = useState(false);

  const {
    register,
    handleSubmit,
    formState: { errors, isSubmitting },
  } = useForm<LoginFormValues>({
    resolver: zodResolver(loginSchema),
    defaultValues: { email: '', password: '' },
  });

  if (isAuthenticated) {
    return <Navigate to="/dashboard" replace />;
  }

  const fromPath =
    (location.state as { from?: { pathname?: string } } | null)?.from?.pathname ?? '/dashboard';

  const onSubmit = async (values: LoginFormValues) => {
    setServerError(null);
    try {
      await login(values);
      navigate(fromPath, { replace: true });
    } catch (err) {
      if (err instanceof ApiClientError) {
        if (err.status === 401) {
          setServerError('Email hoặc mật khẩu không chính xác.');
        } else if (err.status === 403 && err.message.toLowerCase().includes('locked')) {
          setServerError('Tài khoản của bạn đã bị khóa. Vui lòng liên hệ Ban quản trị.');
        } else if (err.status === 403) {
          setServerError('Tài khoản chưa được kích hoạt hoặc không có quyền đăng nhập.');
        } else {
          setServerError(err.message);
        }
      } else {
        setServerError('Đăng nhập thất bại. Vui lòng thử lại.');
      }
    }
  };

  return (
    <div className="relative flex min-h-screen items-center justify-center overflow-hidden bg-sidebar px-4 py-8 sm:px-6 lg:px-10">
      {!bgFailed && (
        <img
          src="/images/login-residence-hero.jpg"
          alt=""
          aria-hidden="true"
          onError={() => setBgFailed(true)}
          className="absolute inset-0 h-full w-full object-cover object-center"
        />
      )}

      <div
        aria-hidden="true"
        className="absolute inset-0 bg-gradient-to-br from-sidebar/86 via-primary-dark/74 to-primary/58"
      />

      <div className="relative z-10 mx-auto grid w-full max-w-5xl grid-cols-1 items-center gap-8 lg:grid-cols-12">
        <div className="hidden text-white lg:col-span-6 lg:block">
          <div className="inline-flex items-center gap-2 rounded-full border border-white/20 bg-white/10 px-3.5 py-1.5 text-xs font-medium text-primary-light backdrop-blur-xs">
            <Sparkles className="h-3.5 w-3.5 text-accent" />
            <span>Không gian sống văn minh · Vận hành chuẩn mực</span>
          </div>

          <h1 className="mt-5 text-3xl font-bold leading-tight tracking-tight text-white xl:text-4xl">
            Quản lý vận hành chung cư BlueMoon toàn diện
          </h1>
          <p className="mt-3 max-w-lg text-sm leading-relaxed text-primary-light/90">
            Kết nối liền mạch giữa Ban quản lý, Kế toán và Cư dân — minh bạch từ hồ sơ căn hộ,
            cư trú, biểu phí đến hóa đơn và thanh toán trực tuyến.
          </p>

          <div className="mt-7 grid grid-cols-1 gap-3 sm:grid-cols-2">
            <div className="rounded-xl border border-white/15 bg-sidebar/55 p-4 backdrop-blur-xs">
              <Building2 className="h-5 w-5 text-accent" />
              <p className="mt-2 text-sm font-semibold text-white">Quản trị tòa nhà & căn hộ</p>
              <p className="mt-0.5 text-xs text-primary-light/80">
                Theo dõi tỷ lệ lấp đầy, hồ sơ cư dân và hợp đồng tập trung.
              </p>
            </div>
            <div className="rounded-xl border border-white/15 bg-sidebar/55 p-4 backdrop-blur-xs">
              <ShieldCheck className="h-5 w-5 text-accent" />
              <p className="mt-2 text-sm font-semibold text-white">Công nợ & thanh toán minh bạch</p>
              <p className="mt-0.5 text-xs text-primary-light/80">
                Tra cứu hóa đơn theo kỳ và thanh toán trực tuyến an toàn.
              </p>
            </div>
          </div>
        </div>

        <div className="mx-auto w-full max-w-md lg:col-span-6 lg:ml-auto lg:mr-0">
          <div className="rounded-2xl border border-border/90 border-t-4 border-t-primary bg-surface/98 p-6 shadow-xl backdrop-blur-xs sm:p-8">
            <div className="mb-6 flex flex-col items-center text-center">
              <img src={logoUrl} alt="BlueMoon" className="h-12 w-12 rounded-xl shadow-xs" />
              <h2 className="mt-3 text-2xl font-bold tracking-tight text-heading">
                BlueMoon Corp
              </h2>
              <p className="mt-1 text-sm text-muted">
                Đăng nhập hệ thống quản lý vận hành chung cư
              </p>
            </div>

            {serverError && (
              <div className="mb-4">
                <Alert tone="error" message={serverError} />
              </div>
            )}

            <form onSubmit={handleSubmit(onSubmit)} className="space-y-4" noValidate>
              <FormField id="email" label="Email đăng nhập" required error={errors.email?.message}>
                <div className="relative">
                  <Mail className="pointer-events-none absolute left-3 top-2.5 h-4 w-4 text-muted" />
                  <input
                    id="email"
                    type="email"
                    autoComplete="email"
                    placeholder="email@bluemoon.vn"
                    className={`${INPUT_CLASS} pl-9`}
                    {...register('email')}
                  />
                </div>
              </FormField>

              <FormField id="password" label="Mật khẩu" required error={errors.password?.message}>
                <div className="relative">
                  <Lock className="pointer-events-none absolute left-3 top-2.5 h-4 w-4 text-muted" />
                  <input
                    id="password"
                    type="password"
                    autoComplete="current-password"
                    placeholder="••••••••"
                    className={`${INPUT_CLASS} pl-9`}
                    {...register('password')}
                  />
                </div>
              </FormField>

              <Button type="submit" isLoading={isSubmitting} className="w-full" size="lg">
                Đăng nhập
              </Button>
            </form>
          </div>
        </div>
      </div>
    </div>
  );
}
