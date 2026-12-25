import { useEffect, useState } from 'react';
import { useFieldArray, useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { z } from 'zod';
import { Info, Plus, Trash2, X } from 'lucide-react';
import { Button } from '@/components/common/Button';
import { ConfirmDialog } from '@/components/common/ConfirmDialog';
import { FormField, INPUT_CLASS } from '@/components/forms/FormField';
import { feeTypeService } from '@/services/feeTypeService';
import type { FeeType } from '@/types/domain';
import { formatCurrency } from '@/utils/format';

const createInvoiceSchema = z
  .object({
    apartmentId: z.coerce.number().int().positive('Mã căn hộ phải là số dương'),
    invoiceNumber: z.string().trim().min(3, 'Số hóa đơn tối thiểu 3 ký tự').max(50),
    billingMonth: z.string().regex(/^\d{4}-\d{2}$/, 'Vui lòng chọn kỳ tháng hợp lệ'),
    issueDate: z.string().min(1, 'Ngày phát hành là bắt buộc'),
    dueDate: z.string().min(1, 'Hạn thanh toán là bắt buộc'),
    notes: z.string().max(500).optional(),
    details: z
      .array(
        z.object({
          feeTypeId: z.coerce.number().int().positive('Vui lòng chọn loại phí'),
          quantity: z.coerce.number().min(0, 'Số lượng không được âm'),
          description: z.string().max(500).optional(),
        })
      )
      .min(1, 'Hóa đơn phải có ít nhất một khoản phí'),
  })
  .refine((d) => d.dueDate >= d.issueDate, {
    path: ['dueDate'],
    message: 'Hạn thanh toán không được nhỏ hơn ngày phát hành',
  });

export type CreateInvoiceFormValues = z.infer<typeof createInvoiceSchema>;

interface CreateInvoiceModalProps {
  isOpen: boolean;
  onSubmit: (values: CreateInvoiceFormValues) => Promise<void>;
  onClose: () => void;
}

export function CreateInvoiceModal({ isOpen, onSubmit, onClose }: CreateInvoiceModalProps) {
  const [feeTypes, setFeeTypes] = useState<FeeType[]>([]);
  const [pendingValues, setPendingValues] = useState<CreateInvoiceFormValues | null>(null);
  const [isSaving, setIsSaving] = useState(false);

  const today = new Date().toISOString().slice(0, 10);
  const currentMonth = today.slice(0, 7);

  const {
    register,
    control,
    handleSubmit,
    reset,
    watch,
    formState: { errors },
  } = useForm<z.input<typeof createInvoiceSchema>, unknown, CreateInvoiceFormValues>({
    resolver: zodResolver(createInvoiceSchema),
    defaultValues: {
      apartmentId: 1,
      invoiceNumber: `INV-${currentMonth.replace('-', '')}-001`,
      billingMonth: currentMonth,
      issueDate: today,
      dueDate: today,
      notes: '',
      details: [{ feeTypeId: 0, quantity: 1, description: '' }],
    },
  });

  const { fields, append, remove } = useFieldArray({ control, name: 'details' });
  const watchedDetails = watch('details');

  useEffect(() => {
    if (!isOpen) {
      return;
    }
    const loadActiveFees = async () => {
      try {
        const res = await feeTypeService.list({ isActive: true, page: 0, size: 100 });
        setFeeTypes(res.content);
        const defaultFeeId = res.content[0]?.feeTypeId ?? 0;
        reset({
          apartmentId: 1,
          invoiceNumber: `INV-${currentMonth.replace('-', '')}-${String(Date.now()).slice(-4)}`,
          billingMonth: currentMonth,
          issueDate: today,
          dueDate: today,
          notes: '',
          details: [{ feeTypeId: defaultFeeId, quantity: 1, description: '' }],
        });
      } catch {
        setFeeTypes([]);
      }
    };
    void loadActiveFees();
  }, [isOpen, currentMonth, today, reset]);

  if (!isOpen) {
    return null;
  }

  const executeIssue = async (values: CreateInvoiceFormValues) => {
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
          className="max-h-[90vh] w-full max-w-3xl overflow-y-auto rounded-2xl border border-border bg-surface p-6 shadow-xl"
          onClick={(e) => e.stopPropagation()}
        >
          <div className="mb-4 flex items-center justify-between border-b border-border pb-3">
            <h2 className="text-lg font-bold text-heading">Phát hành hóa đơn mới</h2>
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
              <strong>Số tiền được tính tự động:</strong> Hệ thống sẽ tự động áp dụng biểu phí đang
              có hiệu lực theo diện tích căn hộ, số lượng cư dân hoặc chỉ số tiêu thụ tại thời điểm
              phát hành hóa đơn.
            </span>
          </div>

          <form
            onSubmit={handleSubmit((values) => setPendingValues(values))}
            className="space-y-4"
            noValidate
          >
            <div className="grid grid-cols-1 gap-4 sm:grid-cols-3">
              <FormField
                id="apartmentId"
                label="Mã căn hộ"
                required
                error={errors.apartmentId?.message}
              >
                <input id="apartmentId" type="number" min={1} className={INPUT_CLASS} {...register('apartmentId')} />
              </FormField>

              <FormField
                id="invoiceNumber"
                label="Số hóa đơn"
                required
                error={errors.invoiceNumber?.message}
              >
                <input id="invoiceNumber" className={INPUT_CLASS} {...register('invoiceNumber')} />
              </FormField>

              <FormField
                id="billingMonth"
                label="Kỳ thanh toán (Tháng)"
                required
                error={errors.billingMonth?.message}
              >
                <input id="billingMonth" type="month" className={INPUT_CLASS} {...register('billingMonth')} />
              </FormField>
            </div>

            <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
              <FormField id="issueDate" label="Ngày phát hành" required error={errors.issueDate?.message}>
                <input id="issueDate" type="date" className={INPUT_CLASS} {...register('issueDate')} />
              </FormField>

              <FormField id="dueDate" label="Hạn thanh toán" required error={errors.dueDate?.message}>
                <input id="dueDate" type="date" className={INPUT_CLASS} {...register('dueDate')} />
              </FormField>
            </div>

            <div className="space-y-3 rounded-xl border border-border bg-surface-muted/70 p-4">
              <div className="flex items-center justify-between">
                <p className="text-sm font-semibold text-heading">Danh sách khoản phí</p>
                <Button
                  type="button"
                  size="sm"
                  variant="outline"
                  onClick={() =>
                    append({
                      feeTypeId: feeTypes[0]?.feeTypeId ?? 0,
                      quantity: 1,
                      description: '',
                    })
                  }
                >
                  <Plus className="h-3.5 w-3.5" />
                  Thêm khoản phí
                </Button>
              </div>

              {fields.map((field, index) => {
                const selectedFee = feeTypes.find(
                  (ft) => ft.feeTypeId === Number(watchedDetails[index]?.feeTypeId)
                );
                const isMetered = selectedFee?.calculationMethod === 'METERED';

                return (
                  <div
                    key={field.id}
                    className="grid grid-cols-1 gap-3 rounded-lg border border-border bg-surface p-3 sm:grid-cols-12"
                  >
                    <div className="sm:col-span-5">
                      <FormField
                        id={`feeType-${index}`}
                        label="Loại phí"
                        required
                        error={errors.details?.[index]?.feeTypeId?.message}
                      >
                        <select
                          id={`feeType-${index}`}
                          className={INPUT_CLASS}
                          {...register(`details.${index}.feeTypeId`)}
                        >
                          <option value={0}>-- Chọn loại phí --</option>
                          {feeTypes.map((ft) => (
                            <option key={ft.feeTypeId} value={ft.feeTypeId}>
                              {ft.feeName} ({ft.calculationMethod} · {formatCurrency(ft.unitPrice)})
                            </option>
                          ))}
                        </select>
                      </FormField>
                    </div>

                    <div className="sm:col-span-3">
                      <FormField
                        id={`qty-${index}`}
                        label={isMetered ? 'Sản lượng tiêu thụ (nhập tay)' : 'Số lượng do hệ thống xác định'}
                        error={errors.details?.[index]?.quantity?.message}
                      >
                        <input
                          id={`qty-${index}`}
                          type="number"
                          step="0.01"
                          min={0}
                          className={INPUT_CLASS}
                          readOnly={!isMetered}
                          {...register(`details.${index}.quantity`)}
                        />
                      </FormField>
                    </div>

                    <div className="sm:col-span-3">
                      <FormField id={`desc-${index}`} label="Ghi chú dòng">
                        <input
                          id={`desc-${index}`}
                          placeholder="Tùy chọn"
                          className={INPUT_CLASS}
                          {...register(`details.${index}.description`)}
                        />
                      </FormField>
                    </div>

                    <div className="flex items-end justify-end sm:col-span-1">
                      <Button
                        type="button"
                        variant="ghost"
                        size="sm"
                        disabled={fields.length <= 1}
                        onClick={() => remove(index)}
                        aria-label="Xóa dòng phí"
                      >
                        <Trash2 className="h-4 w-4 text-error" />
                      </Button>
                    </div>
                  </div>
                );
              })}
            </div>

            <FormField id="notes" label="Ghi chú hóa đơn" error={errors.notes?.message}>
              <textarea id="notes" rows={2} className={INPUT_CLASS} {...register('notes')} />
            </FormField>

            <div className="flex justify-end gap-2 pt-2">
              <Button variant="outline" type="button" onClick={onClose} disabled={isSaving}>
                Hủy
              </Button>
              <Button type="submit" isLoading={isSaving}>
                Phát hành hóa đơn
              </Button>
            </div>
          </form>
        </div>
      </div>

      <ConfirmDialog
        isOpen={pendingValues !== null}
        title="Xác nhận phát hành hóa đơn"
        description={`Phát hành hóa đơn ${pendingValues?.invoiceNumber ?? ''} cho Căn hộ #${pendingValues?.apartmentId ?? ''} (Kỳ ${pendingValues?.billingMonth ?? ''})? Hệ thống sẽ tự động tính tổng tiền và áp dụng biểu phí hiện hành.`}
        confirmLabel="Xác nhận phát hành"
        isLoading={isSaving}
        onConfirm={() => {
          if (pendingValues) {
            void executeIssue(pendingValues);
          }
        }}
        onCancel={() => setPendingValues(null)}
      />
    </>
  );
}
