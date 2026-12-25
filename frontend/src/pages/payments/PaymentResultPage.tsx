import { useCallback, useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import {
  ArrowLeft,
  CheckCircle2,
  Clock,
  RefreshCw,
  ShieldCheck,
  XCircle,
} from 'lucide-react';
import { PageHeader } from '@/components/common/PageHeader';
import { Button } from '@/components/common/Button';
import { StatusBadge } from '@/components/common/StatusBadge';
import { LoadingState } from '@/components/common/LoadingState';
import { ErrorState } from '@/components/common/ErrorState';
import { DataTable, type TableColumn } from '@/components/tables/DataTable';
import { getLastPaymentOrderId, paymentService } from '@/services/paymentService';
import { ApiClientError } from '@/services/apiClient';
import { useToast } from '@/hooks/useToast';
import type { PaymentDetail, PaymentTransaction } from '@/types/domain';
import { formatCurrency, formatDateTime } from '@/utils/format';

/**
 * Displays verified payment status fetched strictly from GET /api/payments/{id}.
 * NEVER trusts redirect query parameters (such as vnp_ResponseCode) to confirm a payment.
 */
export function PaymentResultPage() {
  const { id } = useParams<{ id: string }>();
  const { showToast } = useToast();

  const resolvedOrderId = id ? Number(id) : getLastPaymentOrderId();

  const [payment, setPayment] = useState<PaymentDetail | null>(null);
  const [isLoading, setIsLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const fetchVerifiedStatus = useCallback(
    async (notify: boolean) => {
      if (!resolvedOrderId || !Number.isFinite(resolvedOrderId) || resolvedOrderId <= 0) {
        setError('Không tìm thấy mã đơn thanh toán cần kiểm tra.');
        setIsLoading(false);
        return;
      }
      setIsLoading(true);
      setError(null);
      try {
        const detail = await paymentService.getById(resolvedOrderId);
        setPayment(detail);
        if (notify) {
          const status = detail.order.paymentStatus;
          if (status === 'SUCCEEDED') {
            showToast({ tone: 'success', title: 'Thanh toán đã được xác nhận thành công!' });
          } else if (status === 'FAILED' || status === 'CANCELLED' || status === 'EXPIRED') {
            showToast({ tone: 'error', title: `Giao dịch ở trạng thái ${status}` });
          } else {
            showToast({
              tone: 'info',
              title: 'Giao dịch đang chờ xác nhận',
              description: 'Trạng thái sẽ tự động cập nhật ngay khi cổng thanh toán hoàn tất đối soát.',
            });
          }
        }
      } catch (err) {
        setError(
          err instanceof ApiClientError
            ? err.message
            : 'Không thể kiểm tra trạng thái thanh toán từ máy chủ.'
        );
      } finally {
        setIsLoading(false);
      }
    },
    [resolvedOrderId, showToast]
  );

  useEffect(() => {
    void fetchVerifiedStatus(false);
  }, [fetchVerifiedStatus]);

  if (isLoading && !payment) {
    return <LoadingState title="Đang xác minh trạng thái thanh toán từ máy chủ..." />;
  }

  if (error || !payment) {
    return (
      <ErrorState
        message={error ?? 'Không tìm thấy đơn thanh toán'}
        onRetry={() => void fetchVerifiedStatus(false)}
      />
    );
  }

  const { order, transactions } = payment;
  const isSucceeded = order.paymentStatus === 'SUCCEEDED';
  const isFailed =
    order.paymentStatus === 'FAILED' ||
    order.paymentStatus === 'CANCELLED' ||
    order.paymentStatus === 'EXPIRED';

  const txColumns: TableColumn<PaymentTransaction>[] = [
    {
      key: 'providerTx',
      header: 'Mã giao dịch cổng TT',
      render: (tx) => tx.providerTransactionId ?? 'Đang chờ',
    },
    { key: 'provider', header: 'Nhà cung cấp', render: (tx) => tx.provider },
    { key: 'amount', header: 'Số tiền', render: (tx) => formatCurrency(tx.amount) },
    {
      key: 'status',
      header: 'Trạng thái',
      render: (tx) => <StatusBadge label={tx.transactionStatus} />,
    },
    { key: 'code', header: 'Mã phản hồi', render: (tx) => tx.responseCode ?? '—' },
    { key: 'message', header: 'Ghi chú', render: (tx) => tx.responseMessage ?? '—' },
    { key: 'time', header: 'Thời gian', render: (tx) => formatDateTime(tx.transactionTime) },
  ];

  return (
    <div className="space-y-6">
      <PageHeader
        title={`Chi tiết thanh toán ${order.orderCode}`}
        description="Thông tin trạng thái giao dịch được đối soát và xác nhận trực tiếp từ hệ thống thanh toán."
        actions={
          <>
            <Link to={`/payments?invoiceId=${order.invoiceId}`}>
              <Button variant="outline" size="sm">
                <ArrowLeft className="h-4 w-4" />
                Quay lại thanh toán
              </Button>
            </Link>
            <Button
              size="sm"
              variant="outline"
              isLoading={isLoading}
              onClick={() => void fetchVerifiedStatus(true)}
            >
              <RefreshCw className="h-4 w-4" />
              Kiểm tra lại trạng thái
            </Button>
          </>
        }
      />

      <section
        className={`rounded-2xl border p-6 shadow-xs ${
          isSucceeded
            ? 'border-success/25 bg-success-bg'
            : isFailed
              ? 'border-error/25 bg-error-bg'
              : 'border-warning/25 bg-warning-bg'
        }`}
      >
        <div className="flex flex-col items-start gap-4 sm:flex-row sm:items-center">
          <div
            className={`flex h-12 w-12 shrink-0 items-center justify-center rounded-full ${
              isSucceeded
                ? 'bg-success/15 text-success'
                : isFailed
                  ? 'bg-error/15 text-error'
                  : 'bg-warning/15 text-warning'
            }`}
          >
            {isSucceeded ? (
              <CheckCircle2 className="h-6 w-6" />
            ) : isFailed ? (
              <XCircle className="h-6 w-6" />
            ) : (
              <Clock className="h-6 w-6" />
            )}
          </div>

          <div className="min-w-0 flex-1">
            <div className="flex flex-wrap items-center gap-2">
              <h2 className="text-lg font-bold text-heading">
                {isSucceeded
                  ? 'Thanh toán thành công'
                  : isFailed
                    ? 'Thanh toán thất bại hoặc đã hủy'
                    : 'Giao dịch đang chờ xác nhận'}
              </h2>
              <StatusBadge label={order.paymentStatus} />
            </div>
            <p className="mt-1 text-sm text-body">
              {isSucceeded
                ? 'Giao dịch đã được xác nhận thành công và công nợ hóa đơn đã được cập nhật.'
                : isFailed
                  ? 'Giao dịch không thành công. Số dư hóa đơn không bị thay đổi; bạn có thể tạo yêu cầu thanh toán mới.'
                  : 'Giao dịch đang trong quá trình xử lý từ cổng thanh toán. Vui lòng bấm "Kiểm tra lại trạng thái" sau ít phút để cập nhật kết quả mới nhất.'}
            </p>
          </div>
        </div>
      </section>

      <section className="rounded-xl border border-border bg-surface p-6 shadow-xs">
        <div className="mb-4 flex items-center gap-2 text-xs font-medium text-info">
          <ShieldCheck className="h-4 w-4" />
          <span>Thông tin giao dịch đã được đối soát từ hệ thống</span>
        </div>
        <dl className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-4">
          <div className="rounded-lg bg-surface-muted p-4">
            <dt className="text-xs text-muted">Mã đơn thanh toán</dt>
            <dd className="mt-1 text-sm font-bold text-heading">{order.orderCode}</dd>
          </div>
          <div className="rounded-lg bg-surface-muted p-4">
            <dt className="text-xs text-muted">Hóa đơn liên quan</dt>
            <dd className="mt-1 text-sm font-semibold text-primary">
              <Link to={`/invoices/${order.invoiceId}`} className="hover:underline">
                Hóa đơn #{order.invoiceId}
              </Link>
            </dd>
          </div>
          <div className="rounded-lg bg-surface-muted p-4">
            <dt className="text-xs text-muted">Số tiền thanh toán</dt>
            <dd className="mt-1 text-base font-bold text-heading">
              {formatCurrency(order.amount)}
            </dd>
          </div>
          <div className="rounded-lg bg-surface-muted p-4">
            <dt className="text-xs text-muted">Phương thức · Thời gian</dt>
            <dd className="mt-1 text-sm font-semibold text-heading">
              {order.paymentMethod} · {formatDateTime(order.createdAt)}
            </dd>
          </div>
        </dl>
      </section>

      <section className="space-y-3">
        <h2 className="text-base font-semibold text-heading">
          Chi tiết các lần thử giao dịch ({transactions.length})
        </h2>
        <DataTable
          columns={txColumns}
          data={transactions}
          rowKey={(tx) => tx.transactionId}
          emptyMessage="Chưa có bản ghi giao dịch từ cổng thanh toán."
        />
      </section>
    </div>
  );
}
