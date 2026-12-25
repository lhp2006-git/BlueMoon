import { useEffect, useState } from 'react';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { z } from 'zod';
import { X } from 'lucide-react';
import { Button } from '@/components/common/Button';
import { ConfirmDialog } from '@/components/common/ConfirmDialog';
import { FormField, INPUT_CLASS } from '@/components/forms/FormField';
import type { FeeType } from '@/types/domain';

const feeTypeSchema = z
  .object({
    buildingId: z
      .string()
      .trim()
      .regex(/^$|^[1-9][0-9]*$/, 'Mã tòa nhà phải là số nguyên dương')
      .optional(),
    feeName: z.string().trim().min(2, 'Tên loại phí tối thiểu 2 ký tự').max(150),
    description: z.string().max(500).optional(),
    calculationMethod: z.enum(['FIXED', 'PER_AREA', 'PER_PERSON', 'METERED']),
    unitPrice: z.coerce.number().min(0, 'Đơn giá không được âm'),
    effectiveFrom: z.string().min(1, 'Ngày bắt đầu hiệu lực là bắt buộc'),
    effectiveTo: z.string().optional(),
    isActive: z.boolean(),
  })
  .refine((d) => !d.effectiveTo || d.effectiveTo >= d.effectiveFrom, {
    path: ['effectiveTo'],
    message: 'Ngày kết thúc hiệu lực không được nhỏ hơn ngày bắt đầu',
  });

export type FeeTypeFormValues = z.infer<typeof feeTypeSchema>;

interface FeeTypeFormModalProps {
  isOpen: boolean;
  editingFeeType: FeeType | null;
  onSubmit: (values: FeeTypeFormValues) => Promise<void>;
  onClose: () => void;
}

export function FeeTypeFormModal({
  isOpen,
  editingFeeType,
  onSubmit,
  onClose,
}: FeeTypeFormModalProps) {
  const isEditing = editingFeeType !== null;
  const [pendingValues, setPendingValues] = useState<FeeTypeFormValues | null>(null);
  const [isSaving, setIsSaving] = useState(false);

  const {
    register,
    handleSubmit,
    reset,
    formState: { errors },
  } = useForm<z.input<typeof feeTypeSchema>, unknown, FeeTypeFormValues>({
    resolver: zodResolver(feeTypeSchema),
    defaultValues: {
      buildingId: '',
      feeName: '',
      description: '',
      calculationMethod: 'PER_AREA',
      unitPrice: 15000,
      effectiveFrom: new Date().toISOString().slice(0, 10),
      effectiveTo: '',
      isActive: true,
    },
  });

  useEffect(() => {
    if (!isOpen) {
      return;
    }
    if (editingFeeType) {
      reset({
        buildingId: editingFeeType.buildingId ? String(editingFeeType.buildingId) : '',
        feeName: editingFeeType.feeName,
        description: editingFeeType.description ?? '',
        calculationMethod: editingFeeType.calculationMethod,
        unitPrice: editingFeeType.unitPrice,
        effectiveFrom: editingFeeType.effectiveFrom,
        effectiveTo: editingFeeType.effectiveTo ?? '',
        isActive: editingFeeType.isActive,
      });
    } else {
      reset({
        buildingId: '',
        feeName: '',
        description: '',
        calculationMethod: 'PER_AREA',
        unitPrice: 15000,
        effectiveFrom: new Date().toISOString().slice(0, 10),
        effectiveTo: '',
        isActive: true,
      });
    }
  }, [isOpen, editingFeeType, reset]);

  if (!isOpen) {
    return null;
  }

  const handleFormSubmit = (values: FeeTypeFormValues) => {
    if (isEditing) {
      setPendingValues(values);
    } else {
      void executeSave(values);
    }
  };

  const executeSave = async (values: FeeTypeFormValues) => {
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
              {isEditing ? `Cập nhật loại phí — ${editingFeeType.feeName}` : 'Thêm loại phí mới'}
            </h2>
            <button
              type="button"
              onClick={onClose}
              disabled={isSaving}
              className="rounded-lg p-1 text-muted transition-colors hover:bg-surface-muted hover:text-heading"
              aria-label="Đóng"
            >
              <X className="h-5 w-5" />
            </button>
          </div>

          <form onSubmit={handleSubmit(handleFormSubmit)} className="space-y-4" noValidate>
            <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
              <FormField id="feeName" label="Tên loại phí" required error={errors.feeName?.message}>
                <input
                  id="feeName"
                  placeholder="Phí quản lý vận hành"
                  className={INPUT_CLASS}
                  {...register('feeName')}
                />
              </FormField>

              <FormField
                id="buildingId"
                label="Mã tòa nhà áp dụng"
                hint="Để trống = Toàn hệ thống (chỉ ADMIN)"
                error={errors.buildingId?.message}
              >
                <input
                  id="buildingId"
                  disabled={isEditing}
                  placeholder="Để trống nếu toàn hệ thống"
                  className={INPUT_CLASS}
                  {...register('buildingId')}
                />
              </FormField>
            </div>

            <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
              <FormField
                id="calculationMethod"
                label="Phương thức tính"
                required
                error={errors.calculationMethod?.message}
              >
                <select id="calculationMethod" className={INPUT_CLASS} {...register('calculationMethod')}>
                  <option value="FIXED">FIXED (Phí cố định)</option>
                  <option value="PER_AREA">PER_AREA (Theo diện tích m²)</option>
                  <option value="PER_PERSON">PER_PERSON (Theo số cư dân)</option>
                  <option value="METERED">METERED (Theo chỉ số sử dụng)</option>
                </select>
              </FormField>

              <FormField id="unitPrice" label="Đơn giá (VND)" required error={errors.unitPrice?.message}>
                <input
                  id="unitPrice"
                  type="number"
                  step="0.01"
                  min={0}
                  className={INPUT_CLASS}
                  {...register('unitPrice')}
                />
              </FormField>
            </div>

            <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
              <FormField
                id="effectiveFrom"
                label="Hiệu lực từ ngày"
                required
                error={errors.effectiveFrom?.message}
              >
                <input id="effectiveFrom" type="date" className={INPUT_CLASS} {...register('effectiveFrom')} />
              </FormField>

              <FormField
                id="effectiveTo"
                label="Hiệu lực đến ngày"
                hint="Để trống nếu vô thời hạn"
                error={errors.effectiveTo?.message}
              >
                <input id="effectiveTo" type="date" className={INPUT_CLASS} {...register('effectiveTo')} />
              </FormField>
            </div>

            <FormField id="description" label="Mô tả" error={errors.description?.message}>
              <textarea id="description" rows={2} className={INPUT_CLASS} {...register('description')} />
            </FormField>

            {isEditing && (
              <label className="flex items-center gap-2 text-sm text-body">
                <input type="checkbox" className="h-4 w-4 rounded border-border accent-primary" {...register('isActive')} />
                <span>Đang áp dụng (ACTIVE)</span>
              </label>
            )}

            <div className="flex justify-end gap-2 pt-2">
              <Button variant="outline" type="button" onClick={onClose} disabled={isSaving}>
                Hủy
              </Button>
              <Button type="submit" isLoading={isSaving}>
                {isEditing ? 'Lưu cập nhật' : 'Tạo loại phí'}
              </Button>
            </div>
          </form>
        </div>
      </div>

      <ConfirmDialog
        isOpen={pendingValues !== null}
        title="Xác nhận cập nhật biểu phí"
        description={`Lưu thay đổi cho loại phí "${pendingValues?.feeName ?? ''}"? Thay đổi sẽ không ảnh hưởng đến các hóa đơn đã phát hành trước đó.`}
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
