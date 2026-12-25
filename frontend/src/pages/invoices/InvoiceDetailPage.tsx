import { useCallback, useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { ArrowLeft, Ban, CreditCard, FileText } from 'lucide-react';
import { PageHeader } from '@/components/common/PageHeader';
import { Button } from '@/components/common/Button';
import { LoadingState } from '@/components/common/LoadingState';
import { ErrorState } from '@/components/common/ErrorState';
import { ConfirmDialog } from '@/components/common/ConfirmDialog';
import { StatusBadge } from '@/components/common/StatusBadge';
import { DataTable, type TableColumn } from '@/components/tables/DataTable';
import { InvoiceStatusBadge, isInvoiceOverdue } from '@/pages/invoices/InvoiceStatusBadge';
import { invoiceService } from '@/services/invoiceService';
import { ApiClientError } from '@/services/apiClient';
import { useAuth } from '@/hooks/useAuth';
import { useToast } from '@/hooks/useToast';
import type { Invoice, InvoiceDetail } from '@/types/domain';
import { formatCurrency, formatDate } from '@/utils/format';

export function InvoiceDetailPage() {
  const { id } = useParams<{ id: string }>();
  const invoiceId = Number(id);
  const { hasAnyRole } = useAuth();
  const { showToast } = useToast();

  const [invoice, setInvoice] = useState<Invoice | null>(null);
  const [isLoading, setIsLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [confirmCancel, setConfirmCancel] = useState(false);
  const [isCancelling, setIsCancelling] = useState(false);

  const canCancel =
    hasAnyRole(['ADMIN', 'MANAGER', 'ACCOUNTANT']) &&
    invoice?.invoiceStatus === 'ISSUED' &&
    invoice.paidAmount === 0;

  const loadInvoice = useCallback(async () => {
    if (!Number.isFinite(invoiceId) || invoiceId <= 0) {
      setError('Mã hóa đơn không hợp lệ');
      setIsLoading(false);
      return;
    }
    setIsLoading(true);
    setError(null);
    try {
      const data = await invoiceService.getById(invoiceId);
      setInvoice(data);
    } catch (err) {
      setError(err instanceof ApiClientError ? err.message : 'Không thể tải chi tiết hóa đơn');
    } finally {
      setIsLoading(false);
    }
  }, [invoiceId]);

  useEffect(() => {
    void loadInvoice();
  }, [loadInvoice]);

  const handleConfirmCancel = async () => {
    setIsCancelling(true);
    try {
      const updated = await invoiceService.cancel(invoiceId);
      setInvoice(updated);
      setConfirmCancel(false);
      showToast({ tone: 'warning', title: `Đã hủy hóa đơn ${updated.invoiceNumber}` });
    } catch (err) {
      showToast({
        tone: 'error',
        title: 'Hủy hóa đơn thất bại',
        description: err instanceof ApiClientError ? err.message : 'Vui lòng thử lại',
      });
    } finally {
      setIsCancelling(false);
    }
  };

  if (isLoading) {
    return <LoadingState title="Đang tải chi tiết hóa đơn..." />;
  }

  if (error || !invoice) {
    return <ErrorState message={error ?? 'Không tìm thấy hóa đơn'} onRetry={() => void loadInvoice()} />;
  }

  const overdue = isInvoiceOverdue(invoice);

  const detailColumns: TableColumn<InvoiceDetail>[] = [
    {
      key: 'name',
      header: 'Khoản phí',
      render: (d) => (
        <div>
          <p className="font-semibold text-heading">{d.feeNameSnapshot}</p>
          {d.description && <p className="text-xs text-muted">{d.description}</p>}
        </div>
      ),
    },
    {
      key: 'method',
      header: 'Cách tính',
      render: (d) => <StatusBadge label={d.calculationMethodSnapshot} tone="info" />,
    },
    { key: 'quantity', header: 'Số lượng', render: (d) => d.quantity },
    { key: 'unitPrice', header: 'Đơn giá', render: (d) => formatCurrency(d.unitPrice) },
    {
      key: 'amount',
      header: 'Thành tiền',
      render: (d) => <span className="font-semibold text-heading">{formatCurrency(d.amount)}</span>,
    },
  ];

  return (
    <div className="space-y-6">
      <PageHeader
        title={`Hóa đơn ${invoice.invoiceNumber}`}
        description={`Kỳ thu ${formatDate(invoice.billingPeriod)} · Căn hộ #${invoice.apartmentId}`}
        actions={
          <>
            <Link to="/invoices">
              <Button variant="outline" size="sm">
                <ArrowLeft className="h-4 w-4" />
                Danh sách hóa đơn
              </Button>
            </Link>
            {canCancel && (
              <Button variant="danger" size="sm" onClick={() => setConfirmCancel(true)}>
                <Ban className="h-4 w-4" />
                Hủy hóa đơn
              </Button>
            )}
            {invoice.remainingAmount > 0 && invoice.invoiceStatus !== 'CANCELLED' && (
              <Link to={`/payments?invoiceId=${invoice.invoiceId}`}>
                <Button size="sm">
                  <CreditCard className="h-4 w-4" />
                  Thanh toán trực tuyến
                </Button>
              </Link>
            )}
          </>
        }
      />

      <section className="rounded-xl border border-border bg-surface p-6 shadow-xs">
        <div className="mb-5 flex flex-wrap items-center justify-between gap-3 border-b border-border pb-4">
          <div className="flex items-center gap-3">
            <div className="flex h-11 w-11 items-center justify-center rounded-xl bg-primary-light text-primary">
              <FileText className="h-5 w-5" />
            </div>
            <div>
              <h2 className="text-base font-bold text-heading">{invoice.invoiceNumber}</h2>
              <p className="text-xs text-muted">
                Phát hành: {formatDate(invoice.issueDate)} · Hạn thanh toán:{' '}
                {formatDate(invoice.dueDate)}
              </p>
            </div>
          </div>
          <InvoiceStatusBadge status={invoice.invoiceStatus} overdue={overdue} />
        </div>

        <dl className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-4">
          <div className="rounded-lg bg-surface-muted p-4">
            <dt className="text-xs text-muted">Căn hộ</dt>
            <dd className="mt-1 text-sm font-semibold text-primary">
              <Link to={`/apartments/${invoice.apartmentId}`} className="hover:underline">
                Căn hộ #{invoice.apartmentId}
              </Link>
            </dd>
          </div>
          <div className="rounded-lg bg-surface-muted p-4">
            <dt className="text-xs text-muted">Tổng tiền hóa đơn</dt>
            <dd className="mt-1 text-base font-bold text-heading">
              {formatCurrency(invoice.totalAmount)}
            </dd>
          </div>
          <div className="rounded-lg border border-success/20 bg-success-bg p-4">
            <dt className="text-xs text-success">Đã thanh toán</dt>
            <dd className="mt-1 text-base font-bold text-success">
              {formatCurrency(invoice.paidAmount)}
            </dd>
          </div>
          <div className="rounded-lg border border-warning/20 bg-warning-bg p-4">
            <dt className="text-xs text-warning">Công nợ còn lại</dt>
            <dd className="mt-1 text-base font-bold text-warning">
              {formatCurrency(invoice.remainingAmount)}
            </dd>
          </div>
        </dl>

        {invoice.notes && (
          <p className="mt-4 rounded-lg bg-surface-muted px-4 py-2.5 text-xs text-body">
            <strong>Ghi chú:</strong> {invoice.notes}
          </p>
        )}
      </section>

      <section className="space-y-3">
        <h2 className="text-base font-semibold text-heading">
          Chi tiết các khoản phí ({invoice.details.length})
        </h2>
        <DataTable
          columns={detailColumns}
          data={invoice.details}
          rowKey={(d) => d.invoiceDetailId}
          emptyMessage="Hóa đơn chưa có dòng chi tiết phí nào."
        />
      </section>

      <ConfirmDialog
        isOpen={confirmCancel}
        title="Xác nhận hủy hóa đơn"
        description={`Bạn có chắc muốn hủy hóa đơn ${invoice.invoiceNumber}? Trạng thái sẽ chuyển sang CANCELLED và không thể khôi phục.`}
        confirmLabel="Xác nhận hủy"
        variant="danger"
        isLoading={isCancelling}
        onConfirm={() => void handleConfirmCancel()}
        onCancel={() => setConfirmCancel(false)}
      />
    </div>
  );
}
