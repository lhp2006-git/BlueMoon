import { useEffect, useState } from 'react';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { z } from 'zod';
import { Info, X } from 'lucide-react';
import { Button } from '@/components/common/Button';
import { FormField, INPUT_CLASS } from '@/components/forms/FormField';

const ownershipSchema = z
  .object({
    residentId: z.coerce.number().int().positive('Mã cư dân phải là số dương'),
    ownershipShare: z.coerce
      .number()
      .min(0.01, 'Tỷ lệ sở hữu phải lớn hơn 0%')
      .max(100, 'Tỷ lệ sở hữu tối đa 100%'),
    validFrom: z.string().min(1, 'Ngày bắt đầu sở hữu là bắt buộc'),
    validTo: z.string().optional(),
  })
  .refine((d) => !d.validTo || d.validTo >= d.validFrom, {
    path: ['validTo'],
    message: 'Ngày kết thúc không được nhỏ hơn ngày bắt đầu',
  });

export type OwnershipFormValues = z.infer<typeof ownershipSchema>;

interface OwnershipFormModalProps {
  isOpen: boolean;
  apartmentCode: string;
  currentActiveShareTotal: number;
  onSubmit: (values: OwnershipFormValues) => Promise<void>;
  onClose: () => void;
}

export function OwnershipFormModal({
  isOpen,
  apartmentCode,
  currentActiveShareTotal,
  onSubmit,
  onClose,
}: OwnershipFormModalProps) {
  const [isSaving, setIsSaving] = useState(false);

  const remainingShare = Math.max(0, Number((100 - currentActiveShareTotal).toFixed(2)));

  const {
    register,
    handleSubmit,
    reset,
    setError,
    formState: { errors },
  } = useForm<z.input<typeof ownershipSchema>, unknown, OwnershipFormValues>({
    resolver: zodResolver(ownershipSchema),
    defaultValues: {
      residentId: 1,
      ownershipShare: remainingShare > 0 ? remainingShare : 100,
      validFrom: new Date().toISOString().slice(0, 10),
      validTo: '',
    },
  });

  useEffect(() => {
    if (isOpen) {
      reset({
        residentId: 1,
        ownershipShare: remainingShare > 0 ? remainingShare : 100,
        validFrom: new Date().toISOString().slice(0, 10),
        validTo: '',
      });
    }
  }, [isOpen, remainingShare, reset]);

  if (!isOpen) {
    return null;
  }

  const handleFormSubmit = async (values: OwnershipFormValues) => {
    if (!values.validTo && values.ownershipShare + currentActiveShareTotal > 100.0001) {
      setError('ownershipShare', {
        message: `Tổng tỷ lệ đồng sở hữu hiện tại không được vượt quá 100% (còn lại ${remainingShare}%)`,
      });
      return;
    }
    setIsSaving(true);
    try {
      await onSubmit(values);
      onClose();
    } finally {
      setIsSaving(false);
    }
  };

  return (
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
        <div className="mb-4 flex items-center justify-between border-b border-border pb-3">
          <div>
            <h2 className="text-lg font-bold text-heading">
              Ghi nhận Chủ sở hữu — {apartmentCode}
            </h2>
            <p className="text-xs text-muted">
              Tổng tỷ lệ đang sở hữu: {currentActiveShareTotal}% / 100%
            </p>
          </div>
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

        <div className="mb-4 flex items-start gap-2 rounded-lg border border-info/20 bg-info-bg px-3.5 py-2.5 text-xs text-info">
          <Info className="mt-0.5 h-4 w-4 shrink-0 text-info" />
          <span>
            Quyền sở hữu tách biệt với cư trú thực tế: ghi nhận chủ sở hữu sẽ <strong>không</strong>{' '}
            tự động xếp người này vào danh sách đang sinh sống tại căn hộ.
          </span>
        </div>

        <form onSubmit={handleSubmit(handleFormSubmit)} className="space-y-4" noValidate>
          <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
            <FormField id="residentId" label="Mã cư dân" required error={errors.residentId?.message}>
              <input id="residentId" type="number" min={1} className={INPUT_CLASS} {...register('residentId')} />
            </FormField>

            <FormField
              id="ownershipShare"
              label="Tỷ lệ sở hữu (%)"
              required
              hint={`Còn trống hiện tại: ${remainingShare}%`}
              error={errors.ownershipShare?.message}
            >
              <input
                id="ownershipShare"
                type="number"
                step="0.01"
                min="0.01"
                max="100"
                className={INPUT_CLASS}
                {...register('ownershipShare')}
              />
            </FormField>
          </div>

          <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
            <FormField id="validFrom" label="Hiệu lực từ ngày" required error={errors.validFrom?.message}>
              <input id="validFrom" type="date" className={INPUT_CLASS} {...register('validFrom')} />
            </FormField>

            <FormField
              id="validTo"
              label="Đến ngày (tùy chọn)"
              hint="Để trống nếu đang sở hữu"
              error={errors.validTo?.message}
            >
              <input id="validTo" type="date" className={INPUT_CLASS} {...register('validTo')} />
            </FormField>
          </div>

          <div className="flex justify-end gap-2 pt-2">
            <Button variant="outline" type="button" onClick={onClose} disabled={isSaving}>
              Hủy
            </Button>
            <Button type="submit" isLoading={isSaving}>
              Ghi nhận sở hữu
            </Button>
          </div>
        </form>
      </div>
    </div>
  );
}
