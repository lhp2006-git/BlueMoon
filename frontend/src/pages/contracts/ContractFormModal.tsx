import { useEffect, useState } from 'react';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { z } from 'zod';
import { X } from 'lucide-react';
import { Button } from '@/components/common/Button';
import { ConfirmDialog } from '@/components/common/ConfirmDialog';
import { FormField, INPUT_CLASS } from '@/components/forms/FormField';
import type { Contract } from '@/types/domain';

const contractSchema = z
  .object({
    apartmentId: z.coerce.number().int().positive('Mã căn hộ phải là số dương'),
    lessorResidentId: z.coerce.number().int().positive('Mã bên cho thuê phải là số dương'),
    tenantResidentId: z.coerce.number().int().positive('Mã người thuê phải là số dương'),
    contractNumber: z.string().trim().min(2, 'Số hợp đồng không được để trống').max(50),
    startDate: z.string().min(1, 'Ngày bắt đầu là bắt buộc'),
    endDate: z.string().min(1, 'Ngày kết thúc là bắt buộc'),
    monthlyRent: z.coerce.number().min(0, 'Tiền thuê tháng không được âm'),
    depositAmount: z.coerce.number().min(0, 'Tiền đặt cọc không được âm'),
    contractStatus: z.enum(['DRAFT', 'ACTIVE', 'EXPIRED', 'TERMINATED']),
    notes: z.string().max(1000).optional(),
  })
  .refine((d) => d.lessorResidentId !== d.tenantResidentId, {
    path: ['tenantResidentId'],
    message: 'Bên cho thuê và người thuê không được là cùng một cư dân',
  })
  .refine((d) => d.endDate >= d.startDate, {
    path: ['endDate'],
    message: 'Ngày kết thúc hợp đồng không được nhỏ hơn ngày bắt đầu',
  });

export type ContractFormValues = z.infer<typeof contractSchema>;

interface ContractFormModalProps {
  isOpen: boolean;
  editingContract: Contract | null;
  onSubmit: (values: ContractFormValues) => Promise<void>;
  onClose: () => void;
}

export function ContractFormModal({
  isOpen,
  editingContract,
  onSubmit,
  onClose,
}: ContractFormModalProps) {
  const isEditing = editingContract !== null;
  const isClosedHistory =
    editingContract?.contractStatus === 'TERMINATED' ||
    editingContract?.contractStatus === 'EXPIRED';

  const [pendingValues, setPendingValues] = useState<ContractFormValues | null>(null);
  const [isSaving, setIsSaving] = useState(false);

  const {
    register,
    handleSubmit,
    reset,
    formState: { errors },
  } = useForm<z.input<typeof contractSchema>, unknown, ContractFormValues>({
    resolver: zodResolver(contractSchema),
    defaultValues: {
      apartmentId: 1,
      lessorResidentId: 1,
      tenantResidentId: 2,
      contractNumber: '',
      startDate: new Date().toISOString().slice(0, 10),
      endDate: '',
      monthlyRent: 10000000,
      depositAmount: 20000000,
      contractStatus: 'DRAFT',
      notes: '',
    },
  });

  useEffect(() => {
    if (!isOpen) {
      return;
    }
    if (editingContract) {
      reset({
        apartmentId: editingContract.apartmentId,
        lessorResidentId: editingContract.lessorResidentId,
        tenantResidentId: editingContract.tenantResidentId,
        contractNumber: editingContract.contractNumber,
        startDate: editingContract.startDate,
        endDate: editingContract.endDate,
        monthlyRent: editingContract.monthlyRent,
        depositAmount: editingContract.depositAmount,
        contractStatus: editingContract.contractStatus,
        notes: editingContract.notes ?? '',
      });
    } else {
      reset({
        apartmentId: 1,
        lessorResidentId: 1,
        tenantResidentId: 2,
        contractNumber: '',
        startDate: new Date().toISOString().slice(0, 10),
        endDate: '',
        monthlyRent: 10000000,
        depositAmount: 20000000,
        contractStatus: 'DRAFT',
        notes: '',
      });
    }
  }, [isOpen, editingContract, reset]);

  if (!isOpen) {
    return null;
  }

  const handleFormSubmit = (values: ContractFormValues) => {
    if (isEditing) {
      setPendingValues(values);
    } else {
      void executeSave(values);
    }
  };

  const executeSave = async (values: ContractFormValues) => {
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
          className="max-h-[90vh] w-full max-w-2xl overflow-y-auto rounded-2xl border border-border bg-surface p-6 shadow-xl"
          onClick={(e) => e.stopPropagation()}
        >
          <div className="mb-5 flex items-center justify-between border-b border-border pb-3">
            <h2 className="text-lg font-bold text-heading">
              {isEditing
                ? `Cập nhật hợp đồng ${editingContract.contractNumber}`
                : 'Tạo hợp đồng thuê mới'}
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
              <FormField
                id="contractNumber"
                label="Số hợp đồng"
                required
                error={errors.contractNumber?.message}
              >
                <input
                  id="contractNumber"
                  disabled={isEditing}
                  placeholder="HD-2026-A101-01"
                  className={INPUT_CLASS}
                  {...register('contractNumber')}
                />
              </FormField>

              <FormField
                id="apartmentId"
                label="Mã căn hộ"
                required
                error={errors.apartmentId?.message}
              >
                <input
                  id="apartmentId"
                  type="number"
                  min={1}
                  disabled={isEditing}
                  className={INPUT_CLASS}
                  {...register('apartmentId')}
                />
              </FormField>
            </div>

            <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
              <FormField
                id="lessorResidentId"
                label="Mã bên cho thuê"
                required
                error={errors.lessorResidentId?.message}
              >
                <input
                  id="lessorResidentId"
                  type="number"
                  min={1}
                  disabled={isEditing}
                  className={INPUT_CLASS}
                  {...register('lessorResidentId')}
                />
              </FormField>

              <FormField
                id="tenantResidentId"
                label="Mã người thuê"
                required
                error={errors.tenantResidentId?.message}
              >
                <input
                  id="tenantResidentId"
                  type="number"
                  min={1}
                  disabled={isEditing}
                  className={INPUT_CLASS}
                  {...register('tenantResidentId')}
                />
              </FormField>
            </div>

            <div className="grid grid-cols-1 gap-4 sm:grid-cols-3">
              <FormField id="startDate" label="Ngày bắt đầu" required error={errors.startDate?.message}>
                <input
                  id="startDate"
                  type="date"
                  disabled={isClosedHistory}
                  className={INPUT_CLASS}
                  {...register('startDate')}
                />
              </FormField>

              <FormField id="endDate" label="Ngày kết thúc" required error={errors.endDate?.message}>
                <input
                  id="endDate"
                  type="date"
                  disabled={isClosedHistory}
                  className={INPUT_CLASS}
                  {...register('endDate')}
                />
              </FormField>

              <FormField
                id="contractStatus"
                label="Trạng thái"
                required
                error={errors.contractStatus?.message}
              >
                <select
                  id="contractStatus"
                  disabled={isClosedHistory}
                  className={INPUT_CLASS}
                  {...register('contractStatus')}
                >
                  <option value="DRAFT">DRAFT (Nháp)</option>
                  <option value="ACTIVE">ACTIVE (Hiệu lực)</option>
                  <option value="EXPIRED">EXPIRED (Hết hạn)</option>
                  <option value="TERMINATED">TERMINATED (Thanh lý/Chấm dứt)</option>
                </select>
              </FormField>
            </div>

            <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
              <FormField
                id="monthlyRent"
                label="Giá thuê hàng tháng (VND)"
                required
                error={errors.monthlyRent?.message}
              >
                <input
                  id="monthlyRent"
                  type="number"
                  min={0}
                  disabled={isClosedHistory}
                  className={INPUT_CLASS}
                  {...register('monthlyRent')}
                />
              </FormField>

              <FormField
                id="depositAmount"
                label="Tiền đặt cọc (VND)"
                required
                error={errors.depositAmount?.message}
              >
                <input
                  id="depositAmount"
                  type="number"
                  min={0}
                  disabled={isClosedHistory}
                  className={INPUT_CLASS}
                  {...register('depositAmount')}
                />
              </FormField>
            </div>

            <FormField id="notes" label="Ghi chú" error={errors.notes?.message}>
              <textarea
                id="notes"
                rows={2}
                disabled={isClosedHistory}
                className={INPUT_CLASS}
                {...register('notes')}
              />
            </FormField>

            <div className="flex justify-end gap-2 pt-2">
              <Button variant="outline" type="button" onClick={onClose} disabled={isSaving}>
                Đóng
              </Button>
              {!isClosedHistory && (
                <Button type="submit" isLoading={isSaving}>
                  {isEditing ? 'Lưu cập nhật' : 'Tạo hợp đồng'}
                </Button>
              )}
            </div>
          </form>
        </div>
      </div>

      <ConfirmDialog
        isOpen={pendingValues !== null}
        title="Xác nhận cập nhật hợp đồng"
        description={`Lưu thay đổi cho hợp đồng ${pendingValues?.contractNumber ?? ''} với trạng thái ${pendingValues?.contractStatus ?? ''}?`}
        confirmLabel="Xác nhận lưu"
        variant={
          pendingValues?.contractStatus === 'TERMINATED' ||
          pendingValues?.contractStatus === 'EXPIRED'
            ? 'danger'
            : 'primary'
        }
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
