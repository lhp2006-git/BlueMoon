import { useCallback, useEffect, useState } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import {
  CreditCard,
  ExternalLink,
  Eye,
  FileText,
  Lock,
  RefreshCw,
  ShieldCheck,
} from 'lucide-react';
import { PageHeader } from '@/components/common/PageHeader';
import { Button } from '@/components/common/Button';
import { StatusBadge } from '@/components/common/StatusBadge';
import { LoadingState } from '@/components/common/LoadingState';
import { ErrorState } from '@/components/common/ErrorState';
import { EmptyState } from '@/components/common/EmptyState';
import { ConfirmDialog } from '@/components/common/ConfirmDialog';
import { DataTable, type TableColumn } from '@/components/tables/DataTable';
import { InvoiceStatusBadge, isInvoiceOverdue } from '@/pages/invoices/InvoiceStatusBadge';
import { invoiceService } from '@/services/invoiceService';
import { paymentService } from '@/services/paymentService';
import { ApiClientError } from '@/services/apiClient';
import { useToast } from '@/hooks/useToast';
import type { Invoice, PaymentDetail, PaymentInitiationResult } from '@/types/domain';
import { formatCurrency, formatDate, formatDateTime } from '@/utils/format';

type SandboxProviderChoice = 'VNPAY' | 'VIETQR';
type PaymentOptionMode = 'FULL' | 'HALF';

export function PaymentsPage() {
  const [searchParams, setSearchParams] = useSearchParams();
  const { showToast } = useToast();

  const [invoices, setInvoices] = useState<Invoice[]>([]);
  const [selectedInvoice, setSelectedInvoice] = useState<Invoice | null>(null);
  const [history, setHistory] = useState<PaymentDetail[]>([]);
  const [provider, setProvider] = useState<SandboxProviderChoice>('VNPAY');
  const [paymentMode, setPaymentMode] = useState<PaymentOptionMode>('FULL');
  const [initiated, setInitiated] = useState<PaymentInitiationResult | null>(null);
  const [confirmOpen, setConfirmOpen] = useState(false);

  const [isLoadingInvoices, setIsLoadingInvoices] = useState(true);
  const [isLoadingHistory, setIsLoadingHistory] = useState(false);
  const [isInitiating, setIsInitiating] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const queryInvoiceId = Number(searchParams.get('invoiceId')) || null;

  const loadSelectedInvoiceAndHistory = useCallback(async (invoiceId: number) => {
    setIsLoadingHistory(true);
    setInitiated(null);
    try {
      const [invDetail, paymentPage] = await Promise.all([
        invoiceService.getById(invoiceId),
        paymentService.listByInvoice(invoiceId, {
          page: 0,
          size: 20,
          sortBy: 'createdAt',
          direction: 'DESC',
        }),
      ]);
      setSelectedInvoice(invDetail);
      setHistory(paymentPage.content);
    } catch (err) {
      setError(
        err instanceof ApiClientError
          ? err.message
          : 'Không thể tải thông tin hóa đơn và lịch sử giao dịch.'
      );
    } finally {
      setIsLoadingHistory(false);
    }
  }, []);

  const loadAccessibleInvoices = useCallback(async (preferredInvoiceId?: number | null) => {
    setIsLoadingInvoices(true);
    setError(null);
    try {
      // Backend automatically filters invoices to apartments the authenticated user can access
      const res = await invoiceService.list({
        page: 0,
        size: 50,
        sortBy: 'dueDate',
        direction: 'DESC',
      });
      setInvoices(res.content);

      const initialTarget =
        (preferredInvoiceId &&
          res.content.find((i) => i.invoiceId === preferredInvoiceId)?.invoiceId) ??
        res.content.find((i) => i.remainingAmount > 0 && i.invoiceStatus !== 'CANCELLED')
          ?.invoiceId ??
        res.content[0]?.invoiceId ??
        null;

      if (initialTarget !== null) {
        await loadSelectedInvoiceAndHistory(initialTarget);
      } else {
        setSelectedInvoice(null);
        setHistory([]);
      }
    } catch (err) {
      setError(
        err instanceof ApiClientError
          ? err.message
          : 'Không thể tải danh sách hóa đơn được cấp quyền.'
      );
    } finally {
      setIsLoadingInvoices(false);
    }
  }, [loadSelectedInvoiceAndHistory]);

  useEffect(() => {
    void loadAccessibleInvoices(queryInvoiceId);
  }, [loadAccessibleInvoices]); // eslint-disable-line react-hooks/exhaustive-deps

  const handleSelectInvoice = (invoiceId: number) => {
    setSearchParams({ invoiceId: String(invoiceId) }, { replace: true });
    setPaymentMode('FULL');
    void loadSelectedInvoiceAndHistory(invoiceId);
  };

  // Authoritative read-only amount derived strictly from Backend remainingAmount (never user-editable)
  const payableAmount = selectedInvoice
    ? paymentMode === 'HALF' && selectedInvoice.remainingAmount >= 2
      ? Math.round((selectedInvoice.remainingAmount / 2) * 100) / 100
      : selectedInvoice.remainingAmount
    : 0;

  const canPaySelected =
    selectedInvoice !== null &&
    selectedInvoice.remainingAmount > 0 &&
    selectedInvoice.invoiceStatus !== 'CANCELLED' &&
    selectedInvoice.invoiceStatus !== 'PAID';

  const handleConfirmInitiate = async () => {
    if (!selectedInvoice || !canPaySelected) {
      return;
    }
    setIsInitiating(true);
    try {
      const returnUrl = `${window.location.origin}/payments/result`;
      const result = await paymentService.initiatePayment(
        {
          invoiceId: selectedInvoice.invoiceId,
          requestedAmount: paymentMode === 'HALF' ? payableAmount : undefined,
          paymentMethod: provider,
          idempotencyKey: `bm-web-${selectedInvoice.invoiceId}-${Date.now()}`,
        },
        returnUrl
      );
      setInitiated(result);
      setConfirmOpen(false);
      showToast({
        tone: 'success',
        title: `Đã tạo yêu cầu thanh toán ${result.order.orderCode}`,
        description: 'Vui lòng chuyển sang cổng thanh toán trực tuyến để hoàn tất.',
      });
      await loadSelectedInvoiceAndHistory(selectedInvoice.invoiceId);
    } catch (err) {
      showToast({
        tone: 'error',
        title: 'Khởi tạo thanh toán thất bại',
        description: err instanceof ApiClientError ? err.message : 'Vui lòng thử lại sau',
      });
    } finally {
      setIsInitiating(false);
    }
  };

  const historyColumns: TableColumn<PaymentDetail>[] = [
    {
      key: 'code',
      header: 'Mã đơn thanh toán',
      render: (p) => (
        <Link
          to={`/payments/${p.order.paymentOrderId}`}
          className="font-semibold text-primary hover:text-primary-dark hover:underline"
        >
          {p.order.orderCode}
        </Link>
      ),
    },
    { key: 'method', header: 'Cổng thanh toán', render: (p) => p.order.paymentMethod },
    {
      key: 'amount',
      header: 'Số tiền (VND)',
      render: (p) => <span className="font-semibold">{formatCurrency(p.order.amount)}</span>,
    },
    {
      key: 'status',
      header: 'Trạng thái xác minh',
      render: (p) => <StatusBadge label={p.order.paymentStatus} />,
    },
    {
      key: 'createdAt',
      header: 'Thời gian tạo',
      render: (p) => formatDateTime(p.order.createdAt),
    },
    {
      key: 'detail',
      header: 'Kiểm tra',
      render: (p) => (
        <Link to={`/payments/${p.order.paymentOrderId}`}>
          <Button size="sm" variant="outline">
            <Eye className="h-3.5 w-3.5" />
            Xem trạng thái
          </Button>
        </Link>
      ),
    },
  ];

  return (
    <div className="space-y-6">
      <PageHeader
        title="Thanh toán Trực tuyến"
        description="Chọn hóa đơn cần thanh toán, thực hiện thanh toán qua cổng thanh toán điện tử và theo dõi lịch sử giao dịch."
        actions={
          <Button
            variant="outline"
            size="sm"
            isLoading={isLoadingInvoices}
            onClick={() => void loadAccessibleInvoices()}
          >
            <RefreshCw className="h-4 w-4" />
            Làm mới
          </Button>
        }
      />

      {isLoadingInvoices ? (
        <LoadingState title="Đang tải danh sách hóa đơn của bạn..." />
      ) : error ? (
        <ErrorState message={error} onRetry={() => void loadAccessibleInvoices()} />
      ) : invoices.length === 0 ? (
        <EmptyState
          icon={<FileText className="h-6 w-6" />}
          title="Chưa có hóa đơn nào thuộc quyền truy cập của bạn"
          description="Khi Ban quản lý phát hành hóa đơn cho căn hộ của bạn, danh sách hóa đơn sẽ hiển thị tại đây."
        />
      ) : (
        <div className="grid grid-cols-1 gap-6 lg:grid-cols-12">
          {/* Left column: Accessible Invoices list */}
          <aside className="space-y-3 lg:col-span-5">
            <h2 className="text-sm font-semibold uppercase tracking-wide text-muted">
              Hóa đơn của bạn ({invoices.length})
            </h2>
            <div className="space-y-2.5">
              {invoices.map((inv) => {
                const isSelected = selectedInvoice?.invoiceId === inv.invoiceId;
                return (
                  <button
                    key={inv.invoiceId}
                    type="button"
                    onClick={() => handleSelectInvoice(inv.invoiceId)}
                    className={`w-full rounded-xl border p-4 text-left transition-all ${
                      isSelected
                        ? 'border-primary bg-primary-light/60 ring-2 ring-primary/15'
                        : 'border-border bg-surface hover:border-secondary'
                    }`}
                  >
                    <div className="flex items-start justify-between gap-2">
                      <div>
                        <p className="text-sm font-bold text-heading">{inv.invoiceNumber}</p>
                        <p className="text-xs text-muted">
                          Căn hộ #{inv.apartmentId} · Kỳ {formatDate(inv.billingPeriod)}
                        </p>
                      </div>
                      <InvoiceStatusBadge
                        status={inv.invoiceStatus}
                        overdue={isInvoiceOverdue(inv)}
                      />
                    </div>
                    <div className="mt-3 flex items-center justify-between border-t border-border/70 pt-2 text-xs">
                      <span className="text-muted">Hạn: {formatDate(inv.dueDate)}</span>
                      <span className="font-bold text-heading">
                        Còn nợ: {formatCurrency(inv.remainingAmount)}
                      </span>
                    </div>
                  </button>
                );
              })}
            </div>
          </aside>

          {/* Right column: Selected invoice details, Sandbox checkout, and Payment history */}
          <div className="space-y-6 lg:col-span-7">
            {selectedInvoice && (
              <>
                <section className="rounded-xl border border-border bg-surface p-6 shadow-xs">
                  <div className="mb-4 flex flex-wrap items-center justify-between gap-2 border-b border-border pb-4">
                    <div>
                      <h2 className="text-base font-bold text-heading">
                        {selectedInvoice.invoiceNumber}
                      </h2>
                      <p className="text-xs text-muted">
                        Căn hộ #{selectedInvoice.apartmentId} · Hạn thanh toán{' '}
                        {formatDate(selectedInvoice.dueDate)}
                      </p>
                    </div>
                    <Link
                      to={`/invoices/${selectedInvoice.invoiceId}`}
                      className="text-xs font-medium text-primary hover:text-primary-dark hover:underline"
                    >
                      Xem chi tiết khoản phí
                    </Link>
                  </div>

                  <div className="grid grid-cols-1 gap-3 sm:grid-cols-3">
                    <div className="rounded-lg bg-surface-muted p-3.5">
                      <p className="text-xs text-muted">Tổng hóa đơn</p>
                      <p className="mt-1 text-sm font-bold text-heading">
                        {formatCurrency(selectedInvoice.totalAmount)}
                      </p>
                    </div>
                    <div className="rounded-lg border border-success/20 bg-success-bg p-3.5">
                      <p className="text-xs text-success">Đã thanh toán</p>
                      <p className="mt-1 text-sm font-bold text-success">
                        {formatCurrency(selectedInvoice.paidAmount)}
                      </p>
                    </div>
                    <div className="rounded-lg border border-warning/20 bg-warning-bg p-3.5">
                      <p className="text-xs text-warning">Số tiền cần thanh toán</p>
                      <p className="mt-1 text-base font-bold text-warning">
                        {formatCurrency(selectedInvoice.remainingAmount)}
                      </p>
                    </div>
                  </div>

                  {canPaySelected && (
                    <div className="mt-5 space-y-4 border-t border-border pt-5">
                      <div className="flex items-start gap-2 rounded-lg border border-info/20 bg-info-bg px-3.5 py-2.5 text-xs text-info">
                        <ShieldCheck className="mt-0.5 h-4 w-4 shrink-0 text-info" />
                        <span>
                          Số tiền thanh toán được xác định tự động theo công nợ hóa đơn để đảm bảo
                          chính xác. Hệ thống <strong>không lưu trữ thông tin thẻ ngân hàng</strong>{' '}
                          — bạn sẽ được chuyển sang trang cổng thanh toán bảo mật.
                        </span>
                      </div>

                      <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
                        <div>
                          <p className="mb-2 text-xs font-semibold uppercase text-muted">
                            Hình thức thanh toán
                          </p>
                          <div className="space-y-2">
                            <label className="flex cursor-pointer items-center justify-between rounded-lg border border-border bg-surface px-3 py-2.5 text-sm transition-colors hover:bg-background/60">
                              <span className="flex items-center gap-2">
                                <input
                                  type="radio"
                                  name="paymentMode"
                                  className="accent-primary"
                                  checked={paymentMode === 'FULL'}
                                  onChange={() => setPaymentMode('FULL')}
                                />
                                <span>Thanh toán toàn bộ</span>
                              </span>
                              <span className="font-semibold text-heading">
                                {formatCurrency(selectedInvoice.remainingAmount)}
                              </span>
                            </label>
                            {selectedInvoice.remainingAmount >= 2 && (
                              <label className="flex cursor-pointer items-center justify-between rounded-lg border border-border bg-surface px-3 py-2.5 text-sm transition-colors hover:bg-background/60">
                                <span className="flex items-center gap-2">
                                  <input
                                    type="radio"
                                    name="paymentMode"
                                    className="accent-primary"
                                    checked={paymentMode === 'HALF'}
                                    onChange={() => setPaymentMode('HALF')}
                                  />
                                  <span>Thanh toán một phần (50%)</span>
                                </span>
                                <span className="font-semibold text-heading">
                                  {formatCurrency(
                                    Math.round((selectedInvoice.remainingAmount / 2) * 100) / 100
                                  )}
                                </span>
                              </label>
                            )}
                          </div>
                        </div>

                        <div>
                          <p className="mb-2 text-xs font-semibold uppercase text-muted">
                            Cổng thanh toán
                          </p>
                          <div className="space-y-2">
                            {(['VNPAY', 'VIETQR'] as const).map((p) => (
                              <label
                                key={p}
                                className="flex cursor-pointer items-center justify-between rounded-lg border border-border bg-surface px-3 py-2.5 text-sm transition-colors hover:bg-background/60"
                              >
                                <span className="flex items-center gap-2">
                                  <input
                                    type="radio"
                                    name="provider"
                                    className="accent-primary"
                                    checked={provider === p}
                                    onChange={() => setProvider(p)}
                                  />
                                  <span className="font-medium text-heading">
                                    {p === 'VNPAY' ? 'VNPAY' : 'VietQR'}
                                  </span>
                                </span>
                                <StatusBadge label="TRỰC TUYẾN" tone="info" />
                              </label>
                            ))}
                          </div>
                        </div>
                      </div>

                      <div className="flex flex-col items-start justify-between gap-3 rounded-lg bg-surface-muted p-4 sm:flex-row sm:items-center">
                        <div className="flex items-center gap-2 text-sm">
                          <Lock className="h-4 w-4 text-muted" />
                          <span className="text-body">Số tiền thanh toán:</span>
                          <span className="text-base font-bold text-primary">
                            {formatCurrency(payableAmount)}
                          </span>
                        </div>
                        <Button onClick={() => setConfirmOpen(true)} isLoading={isInitiating}>
                          <CreditCard className="h-4 w-4" />
                          Tiến hành thanh toán
                        </Button>
                      </div>
                    </div>
                  )}

                  {initiated && (
                    <div className="mt-4 rounded-xl border border-success/25 bg-success-bg p-4 text-sm text-heading">
                      <p className="font-semibold text-success">
                        Đơn thanh toán {initiated.order.orderCode} đã sẵn sàng (
                        {formatCurrency(initiated.order.amount)})
                      </p>
                      <p className="mt-1 text-xs text-body">
                        Sau khi hoàn tất giao dịch trên cổng thanh toán, vui lòng quay lại để kiểm
                        tra trạng thái xác nhận mới nhất.
                      </p>
                      <div className="mt-3 flex flex-wrap gap-2">
                        <a
                          href={initiated.paymentUrl}
                          target="_blank"
                          rel="noreferrer"
                          className="inline-flex items-center gap-1.5 rounded-lg bg-success px-3.5 py-2 text-xs font-medium text-white transition-colors hover:bg-success/90"
                        >
                          Mở cổng thanh toán {initiated.provider}
                          <ExternalLink className="h-3.5 w-3.5" />
                        </a>
                        <Link to={`/payments/${initiated.order.paymentOrderId}`}>
                          <Button size="sm" variant="outline">
                            Kiểm tra trạng thái giao dịch
                          </Button>
                        </Link>
                      </div>
                    </div>
                  )}
                </section>

                <section className="space-y-3">
                  <h2 className="text-base font-semibold text-heading">
                    Lịch sử giao dịch của hóa đơn ({history.length})
                  </h2>
                  <DataTable
                    columns={historyColumns}
                    data={history}
                    rowKey={(p) => p.order.paymentOrderId}
                    isLoading={isLoadingHistory}
                    emptyMessage="Hóa đơn này chưa có giao dịch thanh toán nào."
                  />
                </section>
              </>
            )}
          </div>
        </div>
      )}

      <ConfirmDialog
        isOpen={confirmOpen}
        title="Xác nhận thanh toán trực tuyến"
        description={`Tạo yêu cầu thanh toán ${formatCurrency(payableAmount)} cho hóa đơn ${selectedInvoice?.invoiceNumber ?? ''} qua cổng ${provider}?`}
        confirmLabel="Tạo yêu cầu thanh toán"
        isLoading={isInitiating}
        onConfirm={() => void handleConfirmInitiate()}
        onCancel={() => setConfirmOpen(false)}
      />
    </div>
  );
}
