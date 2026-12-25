import { useState } from 'react';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { z } from 'zod';
import { KeyRound, ShieldCheck } from 'lucide-react';
import { PageHeader } from '@/components/common/PageHeader';
import { Button } from '@/components/common/Button';
import { Alert } from '@/components/common/Alert';
import { FormField, INPUT_CLASS } from '@/components/forms/FormField';
import { authService } from '@/services/authService';
import { ApiClientError } from '@/services/apiClient';
import { useToast } from '@/hooks/useToast';

const changePasswordSchema = z
  .object({
    currentPassword: z.string().min(1, 'Vui lòng nhập mật khẩu hiện tại'),
    newPassword: z
      .string()
      .min(8, 'Mật khẩu mới phải có từ 8 đến 100 ký tự')
      .max(100, 'Mật khẩu mới không vượt quá 100 ký tự'),
    confirmNewPassword: z.string().min(1, 'Vui lòng xác nhận mật khẩu mới'),
  })
  .refine((data) => data.newPassword === data.confirmNewPassword, {
    path: ['confirmNewPassword'],
    message: 'Mật khẩu xác nhận không khớp',
  })
  .refine((data) => data.newPassword !== data.currentPassword, {
    path: ['newPassword'],
    message: 'Mật khẩu mới phải khác mật khẩu hiện tại',
  });

type ChangePasswordFormValues = z.infer<typeof changePasswordSchema>;

export function ChangePasswordPage() {
  const { showToast } = useToast();
  const [serverError, setServerError] = useState<string | null>(null);
  const [successMessage, setSuccessMessage] = useState<string | null>(null);

  const {
    register,
    handleSubmit,
    reset,
    formState: { errors, isSubmitting },
  } = useForm<ChangePasswordFormValues>({
    resolver: zodResolver(changePasswordSchema),
    defaultValues: {
      currentPassword: '',
      newPassword: '',
      confirmNewPassword: '',
    },
  });

  const onSubmit = async (values: ChangePasswordFormValues) => {
    setServerError(null);
    setSuccessMessage(null);
    try {
      await authService.changePassword({
        currentPassword: values.currentPassword,
        newPassword: values.newPassword,
      });
      reset();
      setSuccessMessage('Đổi mật khẩu thành công.');
      showToast({
        tone: 'success',
        title: 'Đổi mật khẩu thành công',
        description: 'Mật khẩu mới đã được áp dụng cho tài khoản của bạn.',
      });
    } catch (err) {
      const msg =
        err instanceof ApiClientError
          ? err.message
          : 'Không thể đổi mật khẩu. Vui lòng thử lại.';
      setServerError(msg);
      showToast({ tone: 'error', title: 'Đổi mật khẩu thất bại', description: msg });
    }
  };

  return (
    <div className="max-w-xl">
      <PageHeader
        title="Đổi mật khẩu"
        description="Cập nhật mật khẩu định kỳ để bảo vệ tài khoản quản trị và thông tin căn hộ."
      />

      <div className="rounded-xl border border-border bg-surface p-6 shadow-xs">
        <div className="mb-5 flex items-center gap-3 rounded-lg border border-info/20 bg-info-bg px-4 py-3 text-xs text-info">
          <ShieldCheck className="h-4 w-4 shrink-0 text-info" />
          <span>Mật khẩu mới cần tối thiểu 8 ký tự và khác với mật khẩu hiện tại.</span>
        </div>

        {serverError && (
          <div className="mb-4">
            <Alert tone="error" message={serverError} />
          </div>
        )}

        {successMessage && (
          <div className="mb-4">
            <Alert tone="success" message={successMessage} />
          </div>
        )}

        <form onSubmit={handleSubmit(onSubmit)} className="space-y-4" noValidate>
          <FormField
            id="currentPassword"
            label="Mật khẩu hiện tại"
            required
            error={errors.currentPassword?.message}
          >
            <input
              id="currentPassword"
              type="password"
              autoComplete="current-password"
              className={INPUT_CLASS}
              {...register('currentPassword')}
            />
          </FormField>

          <FormField
            id="newPassword"
            label="Mật khẩu mới"
            required
            hint="Tối thiểu 8 ký tự"
            error={errors.newPassword?.message}
          >
            <input
              id="newPassword"
              type="password"
              autoComplete="new-password"
              className={INPUT_CLASS}
              {...register('newPassword')}
            />
          </FormField>

          <FormField
            id="confirmNewPassword"
            label="Xác nhận mật khẩu mới"
            required
            error={errors.confirmNewPassword?.message}
          >
            <input
              id="confirmNewPassword"
              type="password"
              autoComplete="new-password"
              className={INPUT_CLASS}
              {...register('confirmNewPassword')}
            />
          </FormField>

          <div className="flex justify-end pt-2">
            <Button type="submit" isLoading={isSubmitting}>
              <KeyRound className="h-4 w-4" />
              Cập nhật mật khẩu
            </Button>
          </div>
        </form>
      </div>
    </div>
  );
}
