import { useEffect, useState } from 'react';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { z } from 'zod';
import { X } from 'lucide-react';
import { Button } from '@/components/common/Button';
import { FormField, INPUT_CLASS } from '@/components/forms/FormField';

const apartmentResidentSchema = z
  .object({
    residentId: z.coerce.number().int().positive('Mã cư dân phải là số dương'),
    relationType: z.enum(['OWNER', 'TENANT', 'FAMILY_MEMBER']),
    contractId: z
      .string()
      .trim()
      .regex(/^$|^[1-9][0-9]*$/, 'Mã hợp đồng phải là số nguyên dương')
      .optional(),
    moveInDate: z.string().min(1, 'Ngày bắt đầu cư trú là bắt buộc'),
    moveOutDate: z.string().optional(),
    residentStatus: z.enum(['ACTIVE', 'MOVED_OUT']),
  })
  .refine((d) => !d.moveOutDate || d.moveOutDate >= d.moveInDate, {
    path: ['moveOutDate'],
    message: 'Ngày chuyển đi không được nhỏ hơn ngày bắt đầu cư trú',
  })
  .refine((d) => !(d.residentStatus === 'ACTIVE' && d.moveOutDate), {
    path: ['moveOutDate'],
    message: 'Cư dân đang sinh sống (ACTIVE) không được có ngày chuyển đi',
  })
  .refine((d) => !(d.residentStatus === 'MOVED_OUT' && !d.moveOutDate), {
    path: ['moveOutDate'],
    message: 'Trạng thái đã chuyển đi (MOVED_OUT) bắt buộc có ngày chuyển đi',
  });

export type ApartmentResidentFormValues = z.infer<typeof apartmentResidentSchema>;

interface ApartmentResidentFormModalProps {
  isOpen: boolean;
  apartmentCode: string;
  onSubmit: (values: ApartmentResidentFormValues) => Promise<void>;
  onClose: () => void;
}

export function ApartmentResidentFormModal({
  isOpen,
  apartmentCode,
  onSubmit,
  onClose,
}: ApartmentResidentFormModalProps) {
  const [isSaving, setIsSaving] = useState(false);

  const {
    register,
    handleSubmit,
    reset,
    watch,
    formState: { errors },
  } = useForm<z.input<typeof apartmentResidentSchema>, unknown, ApartmentResidentFormValues>({
    resolver: zodResolver(apartmentResidentSchema),
    defaultValues: {
      residentId: 1,
      relationType: 'FAMILY_MEMBER',
      contractId: '',
      moveInDate: new Date().toISOString().slice(0, 10),
      moveOutDate: '',
      residentStatus: 'ACTIVE',
    },
  });

  const status = watch('residentStatus');

  useEffect(() => {
    if (isOpen) {
      reset({
        residentId: 1,
        relationType: 'FAMILY_MEMBER',
        contractId: '',
        moveInDate: new Date().toISOString().slice(0, 10),
        moveOutDate: '',
        residentStatus: 'ACTIVE',
      });
    }
  }, [isOpen, reset]);

  if (!isOpen) {
    return null;
  }

  const handleFormSubmit = async (values: ApartmentResidentFormValues) => {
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
          <h2 className="text-lg font-bold text-heading">
            Ghi nhận cư dân sinh sống — {apartmentCode}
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
            <FormField id="residentId" label="Mã cư dân" required error={errors.residentId?.message}>
              <input id="residentId" type="number" min={1} className={INPUT_CLASS} {...register('residentId')} />
            </FormField>

            <FormField id="relationType" label="Vai trò cư trú" required error={errors.relationType?.message}>
              <select id="relationType" className={INPUT_CLASS} {...register('relationType')}>
                <option value="OWNER">OWNER (Chủ sở hữu đang sống)</option>
                <option value="TENANT">TENANT (Người thuê)</option>
                <option value="FAMILY_MEMBER">FAMILY_MEMBER (Thành viên gia đình)</option>
              </select>
            </FormField>
          </div>

          <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
            <FormField
              id="contractId"
              label="Mã hợp đồng thuê (tùy chọn)"
              hint="Bắt buộc khớp người thuê nếu gắn hợp đồng"
              error={errors.contractId?.message}
            >
              <input id="contractId" placeholder="Để trống nếu không có" className={INPUT_CLASS} {...register('contractId')} />
            </FormField>

            <FormField id="residentStatus" label="Trạng thái cư trú" required error={errors.residentStatus?.message}>
              <select id="residentStatus" className={INPUT_CLASS} {...register('residentStatus')}>
                <option value="ACTIVE">ACTIVE (Đang sinh sống)</option>
                <option value="MOVED_OUT">MOVED_OUT (Đã chuyển đi — lịch sử)</option>
              </select>
            </FormField>
          </div>

          <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
            <FormField id="moveInDate" label="Ngày bắt đầu cư trú" required error={errors.moveInDate?.message}>
              <input id="moveInDate" type="date" className={INPUT_CLASS} {...register('moveInDate')} />
            </FormField>

            <FormField
              id="moveOutDate"
              label="Ngày chuyển đi"
              required={status === 'MOVED_OUT'}
              hint={status === 'ACTIVE' ? 'Để trống khi đang sinh sống' : 'Bắt buộc >= ngày bắt đầu'}
              error={errors.moveOutDate?.message}
            >
              <input
                id="moveOutDate"
                type="date"
                disabled={status === 'ACTIVE'}
                className={INPUT_CLASS}
                {...register('moveOutDate')}
              />
            </FormField>
          </div>

          <div className="flex justify-end gap-2 pt-2">
            <Button variant="outline" type="button" onClick={onClose} disabled={isSaving}>
              Hủy
            </Button>
            <Button type="submit" isLoading={isSaving}>
              Lưu cư trú
            </Button>
          </div>
        </form>
      </div>
    </div>
  );
}
