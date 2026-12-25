import { useEffect, useState } from 'react';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { z } from 'zod';
import { X } from 'lucide-react';
import { Button } from '@/components/common/Button';
import { ConfirmDialog } from '@/components/common/ConfirmDialog';
import { FormField, INPUT_CLASS } from '@/components/forms/FormField';
import type { Resident } from '@/types/domain';

const residentSchema = z.object({
  fullName: z.string().trim().min(2, 'Họ tên tối thiểu 2 ký tự').max(150, 'Tối đa 150 ký tự'),
  phone: z
    .string()
    .trim()
    .regex(/^$|^[0-9+() -]{8,20}$/, 'Số điện thoại 8–20 ký tự số')
    .optional(),
  email: z.string().trim().email('Email không hợp lệ').or(z.literal('')).optional(),
  dateOfBirth: z
    .string()
    .refine(
      (val) => !val || (val >= '1900-01-01' && val <= new Date().toISOString().slice(0, 10)),
      'Ngày sinh phải từ 1900-01-01 đến hiện tại'
    )
    .optional(),
  userId: z
    .string()
    .trim()
    .regex(/^$|^[1-9][0-9]*$/, 'Mã tài khoản phải là số nguyên dương')
    .optional(),
  status: z.enum(['ACTIVE', 'INACTIVE']),
});

export type ResidentFormValues = z.infer<typeof residentSchema>;

interface ResidentFormModalProps {
  isOpen: boolean;
  editingResident: Resident | null;
  onSubmit: (values: ResidentFormValues) => Promise<void>;
  onClose: () => void;
}

export function ResidentFormModal({
  isOpen,
  editingResident,
  onSubmit,
  onClose,
}: ResidentFormModalProps) {
  const isEditing = editingResident !== null;
  const [pendingValues, setPendingValues] = useState<ResidentFormValues | null>(null);
  const [isSaving, setIsSaving] = useState(false);

  const {
    register,
    handleSubmit,
    reset,
    formState: { errors },
  } = useForm<ResidentFormValues>({
    resolver: zodResolver(residentSchema),
    defaultValues: {
      fullName: '',
      phone: '',
      email: '',
      dateOfBirth: '',
      userId: '',
      status: 'ACTIVE',
    },
  });

  useEffect(() => {
    if (!isOpen) {
      return;
    }
    if (editingResident) {
      reset({
        fullName: editingResident.fullName,
        phone: editingResident.phone ?? '',
        email: editingResident.email ?? '',
        dateOfBirth: editingResident.dateOfBirth ?? '',
        userId: editingResident.userId ? String(editingResident.userId) : '',
        status: editingResident.status,
      });
    } else {
      reset({
        fullName: '',
        phone: '',
        email: '',
        dateOfBirth: '',
        userId: '',
        status: 'ACTIVE',
      });
    }
  }, [isOpen, editingResident, reset]);

  if (!isOpen) {
    return null;
  }

  const handleFormSubmit = (values: ResidentFormValues) => {
    if (isEditing) {
      setPendingValues(values);
    } else {
      void executeSave(values);
    }
  };

  const executeSave = async (values: ResidentFormValues) => {
    setIsSaving(true);
    try {
      await onSubmit(values);
      setPendingValues(null);
      onClose();
    } finally {
      setIsSaving(false);
    }
  };

  return (
    <>
      <div
        className="fixed inset-0 z-40 flex items-center justify-center bg-heading/45 p-4 backdrop-blur-[1px]"
        role="dialog"
        aria-modal="true"
        onClick={() => {
          if (!isSaving) {
            onClose();
          }
        }}
      >
        <div
          className="w-full max-w-lg rounded-2xl border border-border bg-surface p-6 shadow-xl"
          onClick={(e) => e.stopPropagation()}
        >
          <div className="mb-5 flex items-center justify-between border-b border-border pb-3">
            <h2 className="text-lg font-bold text-heading">
              {isEditing ? `Chỉnh sửa hồ sơ — ${editingResident.fullName}` : 'Thêm hồ sơ cư dân mới'}
            </h2>
            <button
              type="button"
              onClick={onClose}
              disabled={isSaving}
              className="rounded-lg p-1 text-muted transition-colors hover:bg-surface-muted hover:text-heading"
              aria-label="Đóng biểu mẫu"
            >
              <X className="h-5 w-5" />
            </button>
          </div>

          <form onSubmit={handleSubmit(handleFormSubmit)} className="space-y-4" noValidate>
            <FormField id="fullName" label="Họ và tên" required error={errors.fullName?.message}>
              <input id="fullName" className={INPUT_CLASS} {...register('fullName')} />
            </FormField>

            <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
              <FormField id="phone" label="Số điện thoại" error={errors.phone?.message}>
                <input id="phone" placeholder="0901234567" className={INPUT_CLASS} {...register('phone')} />
              </FormField>
              <FormField id="email" label="Email" error={errors.email?.message}>
                <input id="email" type="email" className={INPUT_CLASS} {...register('email')} />
              </FormField>
            </div>

            <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
              <FormField id="dateOfBirth" label="Ngày sinh" error={errors.dateOfBirth?.message}>
                <input id="dateOfBirth" type="date" className={INPUT_CLASS} {...register('dateOfBirth')} />
              </FormField>
              <FormField
                id="userId"
                label="Mã tài khoản liên kết (tùy chọn)"
                hint="Để trống nếu không có tài khoản đăng nhập"
                error={errors.userId?.message}
              >
                <input id="userId" placeholder="Để trống nếu chưa có" className={INPUT_CLASS} {...register('userId')} />
              </FormField>
            </div>

            {isEditing && (
              <FormField id="status" label="Trạng thái hồ sơ" required error={errors.status?.message}>
                <select id="status" className={INPUT_CLASS} {...register('status')}>
                  <option value="ACTIVE">ACTIVE (Đang hoạt động)</option>
                  <option value="INACTIVE">INACTIVE (Ngừng hoạt động)</option>
                </select>
              </FormField>
            )}

            <div className="flex justify-end gap-2 pt-2">
              <Button variant="outline" type="button" onClick={onClose} disabled={isSaving}>
                Hủy
              </Button>
              <Button type="submit" isLoading={isSaving}>
                {isEditing ? 'Lưu thay đổi' : 'Tạo hồ sơ'}
              </Button>
            </div>
          </form>
        </div>
      </div>

      <ConfirmDialog
        isOpen={pendingValues !== null}
        title="Xác nhận cập nhật hồ sơ cư dân"
        description={`Lưu thay đổi cho hồ sơ ${pendingValues?.fullName ?? ''}?`}
        confirmLabel="Xác nhận lưu"
        isLoading={isSaving}
        onConfirm={() => {
          if (pendingValues) {
            void executeSave(pendingValues);
          }
        }}
        onCancel={() => setPendingValues(null)}
      />
    </>
  );
}
