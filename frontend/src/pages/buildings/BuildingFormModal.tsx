import { useEffect, useState } from 'react';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { z } from 'zod';
import { X } from 'lucide-react';
import { Button } from '@/components/common/Button';
import { ConfirmDialog } from '@/components/common/ConfirmDialog';
import { FormField, INPUT_CLASS } from '@/components/forms/FormField';
import type { Building } from '@/types/domain';

const buildingSchema = z.object({
  buildingCode: z
    .string()
    .trim()
    .min(1, 'Mã tòa nhà không được để trống')
    .max(30, 'Mã tòa nhà tối đa 30 ký tự')
    .regex(/^[A-Za-z0-9][A-Za-z0-9_-]*$/, 'Chỉ gồm chữ, số, dấu gạch ngang hoặc gạch dưới'),
  buildingName: z
    .string()
    .trim()
    .min(2, 'Tên tòa nhà tối thiểu 2 ký tự')
    .max(150, 'Tên tòa nhà tối đa 150 ký tự'),
  address: z
    .string()
    .trim()
    .min(3, 'Địa chỉ tối thiểu 3 ký tự')
    .max(255, 'Địa chỉ tối đa 255 ký tự'),
  status: z.enum(['ACTIVE', 'INACTIVE', 'MAINTENANCE']),
});

export type BuildingFormValues = z.infer<typeof buildingSchema>;

interface BuildingFormModalProps {
  isOpen: boolean;
  editingBuilding: Building | null;
  onSubmit: (values: BuildingFormValues) => Promise<void>;
  onClose: () => void;
}

export function BuildingFormModal({
  isOpen,
  editingBuilding,
  onSubmit,
  onClose,
}: BuildingFormModalProps) {
  const isEditing = editingBuilding !== null;
  const [pendingValues, setPendingValues] = useState<BuildingFormValues | null>(null);
  const [isSaving, setIsSaving] = useState(false);

  const {
    register,
    handleSubmit,
    reset,
    formState: { errors },
  } = useForm<BuildingFormValues>({
    resolver: zodResolver(buildingSchema),
    defaultValues: {
      buildingCode: '',
      buildingName: '',
      address: '',
      status: 'ACTIVE',
    },
  });

  useEffect(() => {
    if (!isOpen) {
      return;
    }
    if (editingBuilding) {
      reset({
        buildingCode: editingBuilding.buildingCode,
        buildingName: editingBuilding.buildingName,
        address: editingBuilding.address,
        status: editingBuilding.status,
      });
    } else {
      reset({
        buildingCode: '',
        buildingName: '',
        address: '',
        status: 'ACTIVE',
      });
    }
  }, [isOpen, editingBuilding, reset]);

  if (!isOpen) {
    return null;
  }

  const handleFormSubmit = (values: BuildingFormValues) => {
    if (isEditing) {
      setPendingValues(values);
    } else {
      void executeSave(values);
    }
  };

  const executeSave = async (values: BuildingFormValues) => {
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
              {isEditing ? `Chỉnh sửa tòa nhà ${editingBuilding.buildingCode}` : 'Thêm tòa nhà mới'}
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
            <FormField
              id="buildingCode"
              label="Mã tòa nhà"
              required
              hint="Ví dụ: BM-A, TOWER_01"
              error={errors.buildingCode?.message}
            >
              <input
                id="buildingCode"
                placeholder="BM-A"
                className={INPUT_CLASS}
                {...register('buildingCode')}
              />
            </FormField>

            <FormField
              id="buildingName"
              label="Tên tòa nhà"
              required
              error={errors.buildingName?.message}
            >
              <input
                id="buildingName"
                placeholder="BlueMoon Tower A"
                className={INPUT_CLASS}
                {...register('buildingName')}
              />
            </FormField>

            <FormField id="address" label="Địa chỉ" required error={errors.address?.message}>
              <input
                id="address"
                placeholder="123 Nguyễn Trãi, Thanh Xuân, Hà Nội"
                className={INPUT_CLASS}
                {...register('address')}
              />
            </FormField>

            {isEditing && (
              <FormField id="status" label="Trạng thái" required error={errors.status?.message}>
                <select id="status" className={INPUT_CLASS} {...register('status')}>
                  <option value="ACTIVE">ACTIVE (Hoạt động)</option>
                  <option value="MAINTENANCE">MAINTENANCE (Bảo trì)</option>
                  <option value="INACTIVE">INACTIVE (Ngừng hoạt động)</option>
                </select>
              </FormField>
            )}

            <div className="flex justify-end gap-2 pt-2">
              <Button variant="outline" type="button" onClick={onClose} disabled={isSaving}>
                Hủy
              </Button>
              <Button type="submit" isLoading={isSaving}>
                {isEditing ? 'Lưu thay đổi' : 'Tạo tòa nhà'}
              </Button>
            </div>
          </form>
        </div>
      </div>

      <ConfirmDialog
        isOpen={pendingValues !== null}
        title="Xác nhận cập nhật tòa nhà"
        description={`Lưu thay đổi cho tòa nhà ${pendingValues?.buildingCode ?? ''} (${pendingValues?.status ?? ''})?`}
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
