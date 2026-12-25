import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { Calendar, CheckCircle2, Clock, CreditCard, FileText, RefreshCw } from 'lucide-react';
import { ContextualBanner } from '@/components/common/ContextualBanner';
import { StatCard } from '@/components/common/StatCard';
import { Button } from '@/components/common/Button';
import { LoadingState } from '@/components/common/LoadingState';
import { ErrorState } from '@/components/common/ErrorState';
import { StatusBadge } from '@/components/common/StatusBadge';
import { DataTable, type TableColumn } from '@/components/tables/DataTable';
import {
  dashboardService,
  getCurrentBillingPeriod,
  type ResidentDashboardData,
} from '@/services/dashboardService';
import { ApiClientError } from '@/services/apiClient';
import { useAuth } from '@/hooks/useAuth';
import type { Invoice, PaymentDetail } from '@/types/domain';
import { formatCurrency, formatDate, formatDateTime } from '@/utils/format';

export function ResidentDashboardView() {
  const { user } = useAuth();
  const [selectedMonth, setSelectedMonth] = useState<string>(() =>
    getCurrentBillingPeriod().slice(0, 7)
  );
  const [data, setData] = useState<ResidentDashboardData | null>(null);
  const [isLoading, setIsLoading] = useState<boolean>(true);
  const [error, setError] = useState<string | null>(null);

  const billingPeriod = `${selectedMonth}-01`;

  const loadDashboard = useCallback(async () => {
    setIsLoading(true);
    setError(null);
    try {
      const result = await dashboardService.getResidentDashboard(billingPeriod);
      setData(result);
    } catch (err) {
      setError(
        err instanceof ApiClientError
          ? err.message
          : 'Không thể tải dữ liệu hóa đơn và thanh toán của bạn.'
      );
    } finally {
      setIsLoading(false);
    }
  }, [billingPeriod]);

  useEffect(() => {
    void loadDashboard();
  }, [loadDashboard]);

  const invoiceColumns: TableColumn<Invoice>[] = [
    {
      key: 'number',
      header: 'Số hóa đơn',
      render: (inv) => (
        <div className="flex flex-col">
          <Link
            to={`/invoices/${inv.invoiceId}`}
            className="font-semibold text-primary hover:text-primary-dark hover:underline"
          >
            {inv.invoiceNumber}
          </Link>
          <Link
            to={`/apartments/${inv.apartmentId}`}
            className="text-xs text-muted hover:text-primary hover:underline"
          >
            Xem căn hộ #{inv.apartmentId}
          </Link>
        </div>
      ),
    },
    { key: 'period', header: 'Kỳ thu', render: (inv) => formatDate(inv.billingPeriod) },
    { key: 'dueDate', header: 'Hạn TT', render: (inv) => formatDate(inv.dueDate) },
    { key: 'remaining', header: 'Còn lại', render: (inv) => formatCurrency(inv.remainingAmount) },
    {
      key: 'status',
      header: 'Trạng thái',
      render: (inv) => <StatusBadge label={inv.invoiceStatus} />,
    },
    {
      key: 'pay',
      header: 'Thao tác',
      render: (inv) =>
        inv.remainingAmount > 0 && inv.invoiceStatus !== 'CANCELLED' ? (
          <Link to={`/payments?invoiceId=${inv.invoiceId}`}>
            <Button size="sm" variant="outline">
              Thanh toán
            </Button>
          </Link>
        ) : (
          <span className="text-xs text-muted">—</span>
        ),
    },
  ];

  const paymentColumns: TableColumn<PaymentDetail>[] = [
    {
      key: 'code',
      header: 'Mã đơn',
      render: (p) => <span className="font-semibold text-heading">{p.order.orderCode}</span>,
    },
    { key: 'method', header: 'Kênh TT', render: (p) => p.order.paymentMethod },
    { key: 'amount', header: 'Số tiền', render: (p) => formatCurrency(p.order.amount) },
    {
      key: 'status',
      header: 'Trạng thái',
      render: (p) => <StatusBadge label={p.order.paymentStatus} />,
    },
    {
      key: 'createdAt',
      header: 'Thời gian',
      render: (p) => formatDateTime(p.order.createdAt),
    },
  ];

  return (
    <div className="space-y-6">
      <ContextualBanner
        imageSrc="/images/dashboard-community-banner.jpg"
        eyebrow="Cổng thông tin cư dân"
        title={`Xin chào, ${user?.fullName ?? 'Cư dân'}`}
        description="Theo dõi hóa đơn căn hộ, số dư cần thanh toán và lịch sử giao dịch cá nhân."
        actions={
          <div className="flex flex-wrap items-center gap-2">
            <div className="flex items-center gap-1.5 rounded-lg border border-border bg-surface px-2.5 py-1.5">
              <Calendar className="h-4 w-4 text-muted" />
              <input
                type="month"
                aria-label="Chọn kỳ thanh toán"
                value={selectedMonth}
                onChange={(e) => {
                  if (e.target.value) {
                    setSelectedMonth(e.target.value);
                  }
                }}
                className="text-sm text-heading focus:outline-none"
              />
            </div>
            <Button variant="secondary" size="sm" isLoading={isLoading} onClick={() => void loadDashboard()}>
              <RefreshCw className="h-4 w-4" />
              Làm mới
            </Button>
          </div>
        }
      />

      {isLoading ? (
        <LoadingState title="Đang tải thông tin hóa đơn của bạn..." />
      ) : error ? (
        <ErrorState message={error} onRetry={() => void loadDashboard()} />
      ) : (
        data && (
          <>
            <div className="grid grid-cols-1 gap-4 sm:grid-cols-3">
              <StatCard
                title={`Hóa đơn kỳ ${selectedMonth}`}
                value={String(data.totalInvoicesInPeriod)}
                subtitle="Thuộc các căn hộ của bạn"
                icon={<FileText className="h-5 w-5" />}
                accentClass="bg-primary-light text-primary"
              />
              <StatCard
                title="Đã thanh toán trong kỳ"
                value={formatCurrency(data.totalPaidInPeriod)}
                subtitle={`Kỳ ${selectedMonth}`}
                icon={<CheckCircle2 className="h-5 w-5" />}
                accentClass="bg-success-bg text-success"
              />
              <StatCard
                title="Còn phải thanh toán"
                value={formatCurrency(data.totalRemainingInPeriod)}
                subtitle={`Kỳ ${selectedMonth}`}
                icon={<Clock className="h-5 w-5" />}
                accentClass="bg-warning-bg text-warning"
              />
            </div>

            <div className="grid grid-cols-1 gap-6 xl:grid-cols-2">
              <section className="space-y-3">
                <h2 className="flex items-center gap-2 text-base font-semibold text-heading">
                  <FileText className="h-4 w-4 text-primary" />
                  Hóa đơn gần đây của bạn
                </h2>
                <DataTable
                  columns={invoiceColumns}
                  data={data.recentInvoices}
                  rowKey={(inv) => inv.invoiceId}
                  emptyMessage="Bạn chưa có hóa đơn nào."
                />
              </section>

              <section className="space-y-3">
                <h2 className="flex items-center gap-2 text-base font-semibold text-heading">
                  <CreditCard className="h-4 w-4 text-primary" />
                  Giao dịch thanh toán gần đây
                </h2>
                <DataTable
                  columns={paymentColumns}
                  data={data.recentPayments}
                  rowKey={(p) => p.order.paymentOrderId}
                  emptyMessage="Chưa có giao dịch thanh toán nào."
                />
              </section>
            </div>
          </>
        )
      )}
    </div>
  );
}
