import { useEffect, useState } from 'react';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { z } from 'zod';
import { X } from 'lucide-react';
import { Button } from '@/components/common/Button';
import { ConfirmDialog } from '@/components/common/ConfirmDialog';
import { FormField, INPUT_CLASS } from '@/components/forms/FormField';
import type { Apartment, Building } from '@/types/domain';

const apartmentSchema = z.object({
  apartmentCode: z
    .string()
    .trim()
    .min(1, 'Mã căn hộ không được để trống')
    .max(30, 'Mã căn hộ tối đa 30 ký tự')
    .regex(/^[A-Za-z0-9][A-Za-z0-9_-]*$/, 'Chỉ gồm chữ, số, dấu gạch ngang hoặc gạch dưới'),
  floorNumber: z.coerce
    .number()
    .int('Số tầng phải là số nguyên')
    .min(1, 'Số tầng phải lớn hơn hoặc bằng 1'),
  areaM2: z.coerce.number().min(0.01, 'Diện tích phải lớn hơn 0'),
  bedroomCount: z.coerce
    .number()
    .int('Số phòng ngủ phải là số nguyên')
    .min(0, 'Số phòng ngủ không được âm'),
});

export type ApartmentFormValues = z.infer<typeof apartmentSchema>;

interface ApartmentFormModalProps {
  isOpen: boolean;
  editingApartment: Apartment | null;
  buildingLabel?: string;
  buildings?: Building[];
  selectedBuildingId?: number | null;
  onSelectBuilding?: (buildingId: number) => void;
  onSubmit: (values: ApartmentFormValues) => Promise<void>;
  onClose: () => void;
}

export function ApartmentFormModal({
  isOpen,
  editingApartment,
  buildingLabel,
  buildings,
  selectedBuildingId,
  onSelectBuilding,
  onSubmit,
  onClose,
}: ApartmentFormModalProps) {
  const isEditing = editingApartment !== null;
  const [pendingValues, setPendingValues] = useState<ApartmentFormValues | null>(null);
  const [isSaving, setIsSaving] = useState(false);

  const {
    register,
    handleSubmit,
    reset,
    formState: { errors },
  } = useForm<z.input<typeof apartmentSchema>, unknown, ApartmentFormValues>({
    resolver: zodResolver(apartmentSchema),
    defaultValues: {
      apartmentCode: '',
      floorNumber: 1,
      areaM2: 65,
      bedroomCount: 2,
    },
  });

  useEffect(() => {
    if (!isOpen) {
      return;
    }
    if (editingApartment) {
      reset({
        apartmentCode: editingApartment.apartmentCode,
        floorNumber: editingApartment.floorNumber,
        areaM2: editingApartment.areaM2,
        bedroomCount: editingApartment.bedroomCount,
      });
    } else {
      reset({
        apartmentCode: '',
        floorNumber: 1,
        areaM2: 65,
        bedroomCount: 2,
      });
    }
  }, [isOpen, editingApartment, reset]);

  if (!isOpen) {
    return null;
  }

  const handleFormSubmit = (values: ApartmentFormValues) => {
    if (isEditing) {
      setPendingValues(values);
    } else {
      void executeSave(values);
    }
  };

  const executeSave = async (values: ApartmentFormValues) => {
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
            <div>
              <h2 className="text-lg font-bold text-heading">
                {isEditing ? `Chỉnh sửa căn hộ ${editingApartment.apartmentCode}` : 'Thêm căn hộ mới'}
              </h2>
              {buildingLabel && <p className="text-xs text-muted">Thuộc tòa nhà: {buildingLabel}</p>}
            </div>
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
            {!isEditing && buildings && buildings.length > 0 && onSelectBuilding && (
              <FormField id="targetBuildingId" label="Tòa nhà" required>
                <select
                  id="targetBuildingId"
                  className={INPUT_CLASS}
                  value={selectedBuildingId ?? ''}
                  onChange={(e) => onSelectBuilding(Number(e.target.value))}
                >
                  {buildings.map((b) => (
                    <option key={b.buildingId} value={b.buildingId}>
                      {b.buildingCode} — {b.buildingName}
                    </option>
                  ))}
                </select>
              </FormField>
            )}

            <FormField
              id="apartmentCode"
              label="Mã căn hộ"
              required
              hint="Ví dụ: A101, B1205"
              error={errors.apartmentCode?.message}
            >
              <input
                id="apartmentCode"
                placeholder="A101"
                className={INPUT_CLASS}
                {...register('apartmentCode')}
              />
            </FormField>

            <div className="grid grid-cols-1 gap-4 sm:grid-cols-3">
              <FormField id="floorNumber" label="Tầng" required error={errors.floorNumber?.message}>
                <input
                  id="floorNumber"
                  type="number"
                  min={1}
                  className={INPUT_CLASS}
                  {...register('floorNumber')}
                />
              </FormField>

              <FormField id="areaM2" label="Diện tích (m²)" required error={errors.areaM2?.message}>
                <input
                  id="areaM2"
                  type="number"
                  step="0.01"
                  min="0.01"
                  className={INPUT_CLASS}
                  {...register('areaM2')}
                />
              </FormField>

              <FormField
                id="bedroomCount"
                label="Số phòng ngủ"
                required
                error={errors.bedroomCount?.message}
              >
                <input
                  id="bedroomCount"
                  type="number"
                  min={0}
                  className={INPUT_CLASS}
                  {...register('bedroomCount')}
                />
              </FormField>
            </div>

            <div className="flex justify-end gap-2 pt-2">
              <Button variant="outline" type="button" onClick={onClose} disabled={isSaving}>
                Hủy
              </Button>
              <Button type="submit" isLoading={isSaving}>
                {isEditing ? 'Lưu thay đổi' : 'Tạo căn hộ'}
              </Button>
            </div>
          </form>
        </div>
      </div>

      <ConfirmDialog
        isOpen={pendingValues !== null}
        title="Xác nhận cập nhật căn hộ"
        description={`Lưu thay đổi cho căn hộ ${pendingValues?.apartmentCode ?? ''} (Tầng ${pendingValues?.floorNumber ?? ''}, ${pendingValues?.areaM2 ?? ''} m²)?`}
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
