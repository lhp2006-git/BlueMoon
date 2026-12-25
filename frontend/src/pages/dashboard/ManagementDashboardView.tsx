import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import {
  Building2,
  Calendar,
  CheckCircle2,
  Clock,
  CreditCard,
  DoorClosed,
  DoorOpen,
  FileText,
  Home,
  RefreshCw,
  Users,
} from 'lucide-react';
import { ContextualBanner } from '@/components/common/ContextualBanner';
import { StatCard } from '@/components/common/StatCard';
import { Button } from '@/components/common/Button';
import { LoadingState } from '@/components/common/LoadingState';
import { ErrorState } from '@/components/common/ErrorState';
import { StatusBadge } from '@/components/common/StatusBadge';
import { DataTable, type TableColumn } from '@/components/tables/DataTable';
import { INPUT_CLASS } from '@/components/forms/FormField';
import { MonthlyRevenueChart } from '@/pages/dashboard/MonthlyRevenueChart';
import {
  dashboardService,
  getCurrentBillingPeriod,
  type ManagementDashboardData,
} from '@/services/dashboardService';
import { ApiClientError } from '@/services/apiClient';
import { useAuth } from '@/hooks/useAuth';
import { useToast } from '@/hooks/useToast';
import type { Invoice, PaymentDetail } from '@/types/domain';
import { formatCurrency, formatDate, formatDateTime } from '@/utils/format';

export function ManagementDashboardView() {
  const { user } = useAuth();
  const { showToast } = useToast();

  const [selectedMonth, setSelectedMonth] = useState<string>(() =>
    getCurrentBillingPeriod().slice(0, 7)
  );
  const [chartMonths, setChartMonths] = useState<number>(6);
  const [data, setData] = useState<ManagementDashboardData | null>(null);
  const [isLoading, setIsLoading] = useState<boolean>(true);
  const [error, setError] = useState<string | null>(null);

  const billingPeriod = `${selectedMonth}-01`;

  const loadDashboard = useCallback(
    async (notify: boolean) => {
      setIsLoading(true);
      setError(null);
      try {
        const result = await dashboardService.getManagementDashboard(billingPeriod, chartMonths);
        setData(result);
        if (notify) {
          showToast({ tone: 'info', title: `Đã cập nhật Dashboard kỳ ${selectedMonth}` });
        }
      } catch (err) {
        setError(
          err instanceof ApiClientError
            ? err.message
            : 'Không thể tải dữ liệu tổng quan Ban quản lý từ máy chủ.'
        );
      } finally {
        setIsLoading(false);
      }
    },
    [billingPeriod, chartMonths, selectedMonth, showToast]
  );

  useEffect(() => {
    void loadDashboard(false);
  }, [loadDashboard]);

  const invoiceColumns: TableColumn<Invoice>[] = [
    {
      key: 'number',
      header: 'Số hóa đơn',
      render: (inv) => <span className="font-semibold text-heading">{inv.invoiceNumber}</span>,
    },
    { key: 'apartment', header: 'Căn hộ', render: (inv) => `#${inv.apartmentId}` },
    { key: 'dueDate', header: 'Hạn TT', render: (inv) => formatDate(inv.dueDate) },
    { key: 'total', header: 'Tổng tiền', render: (inv) => formatCurrency(inv.totalAmount) },
    {
      key: 'remaining',
      header: 'Còn nợ',
      render: (inv) => (
        <span className="font-semibold text-heading">{formatCurrency(inv.remainingAmount)}</span>
      ),
    },
    {
      key: 'status',
      header: 'Trạng thái',
      render: (inv) => <StatusBadge label={inv.invoiceStatus} />,
    },
  ];

  const paymentColumns: TableColumn<PaymentDetail>[] = [
    {
      key: 'code',
      header: 'Mã đơn',
      render: (p) => <span className="font-semibold text-heading">{p.order.orderCode}</span>,
    },
    { key: 'invoice', header: 'Hóa đơn', render: (p) => `#${p.order.invoiceId}` },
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
        eyebrow="Tổng quan vận hành"
        title={`Xin chào, ${user?.fullName ?? 'Ban quản lý'}`}
        description="Theo dõi vận hành tòa nhà, tỷ lệ lấp đầy căn hộ, cư dân, doanh thu và công nợ theo kỳ."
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

            <select
              aria-label="Khoảng thời gian biểu đồ"
              value={chartMonths}
              onChange={(e) => setChartMonths(Number(e.target.value))}
              className={`${INPUT_CLASS} w-auto`}
            >
              <option value={3}>3 tháng gần nhất</option>
              <option value={6}>6 tháng gần nhất</option>
              <option value={12}>12 tháng gần nhất</option>
            </select>

            <Button
              variant="secondary"
              size="sm"
              isLoading={isLoading}
              onClick={() => void loadDashboard(true)}
            >
              <RefreshCw className="h-4 w-4" />
              Làm mới
            </Button>
          </div>
        }
      />

      {isLoading ? (
        <LoadingState title="Đang tổng hợp số liệu vận hành Ban quản lý..." />
      ) : error ? (
        <ErrorState message={error} onRetry={() => void loadDashboard(false)} />
      ) : (
        data && (
          <>
            <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 xl:grid-cols-4">
              <StatCard
                title="Tổng số tòa nhà"
                value={String(data.totalBuildings)}
                subtitle="Trong phạm vi quản lý"
                icon={<Building2 className="h-5 w-5" />}
                accentClass="bg-primary-light text-primary"
              />
              <StatCard
                title="Tổng số căn hộ"
                value={String(data.totalApartments)}
                subtitle="Toàn bộ tòa nhà được phân công"
                icon={<Home className="h-5 w-5" />}
                accentClass="bg-secondary/15 text-secondary-dark"
              />
              <StatCard
                title="Căn hộ đang có người ở"
                value={String(data.occupiedApartments)}
                subtitle={
                  data.totalApartments > 0
                    ? `Tỷ lệ lấp đầy ${Math.round((data.occupiedApartments / data.totalApartments) * 100)}%`
                    : 'Chưa có căn hộ'
                }
                icon={<DoorClosed className="h-5 w-5" />}
                accentClass="bg-success-bg text-success"
              />
              <StatCard
                title="Căn hộ còn trống"
                value={String(data.vacantApartments)}
                subtitle="Trạng thái VACANT"
                icon={<DoorOpen className="h-5 w-5" />}
                accentClass="bg-info-bg text-info"
              />
              <StatCard
                title="Tổng số cư dân"
                value={String(data.totalResidents)}
                subtitle="Chủ sở hữu, người thuê & gia đình"
                icon={<Users className="h-5 w-5" />}
                accentClass="bg-accent/25 text-primary-dark"
              />
              <StatCard
                title={`Hóa đơn kỳ ${selectedMonth}`}
                value={String(data.periodInvoiceCount)}
                subtitle="Đã phát hành trong kỳ"
                icon={<FileText className="h-5 w-5" />}
                accentClass="bg-primary-light text-primary"
              />
              <StatCard
                title="Tổng tiền đã thu"
                value={formatCurrency(data.totalCollected)}
                subtitle={`Trong kỳ ${selectedMonth}`}
                icon={<CheckCircle2 className="h-5 w-5" />}
                accentClass="bg-success-bg text-success"
              />
              <StatCard
                title="Tổng công nợ chưa thanh toán"
                value={formatCurrency(data.totalUnpaidDebt)}
                subtitle={`Số dư còn lại kỳ ${selectedMonth}`}
                icon={<Clock className="h-5 w-5" />}
                accentClass="bg-warning-bg text-warning"
              />
            </div>

            <MonthlyRevenueChart points={data.monthlyRevenue} />

            <div className="grid grid-cols-1 gap-6 xl:grid-cols-2">
              <section className="space-y-3">
                <div className="flex items-center justify-between">
                  <h2 className="flex items-center gap-2 text-base font-semibold text-heading">
                    <FileText className="h-4 w-4 text-primary" />
                    Các hóa đơn gần đây (Kỳ {selectedMonth})
                  </h2>
                  <Link to="/invoices" className="text-xs font-medium text-primary hover:text-primary-dark hover:underline">
                    Xem tất cả
                  </Link>
                </div>
                <DataTable
                  columns={invoiceColumns}
                  data={data.recentInvoices}
                  rowKey={(inv) => inv.invoiceId}
                  emptyMessage={`Chưa có hóa đơn nào trong kỳ ${selectedMonth}.`}
                />
              </section>

              <section className="space-y-3">
                <div className="flex items-center justify-between">
                  <h2 className="flex items-center gap-2 text-base font-semibold text-heading">
                    <CreditCard className="h-4 w-4 text-primary" />
                    Các giao dịch thanh toán gần đây
                  </h2>
                  <Link to="/payments" className="text-xs font-medium text-primary hover:text-primary-dark hover:underline">
                    Quản lý thanh toán
                  </Link>
                </div>
                <DataTable
                  columns={paymentColumns}
                  data={data.recentPayments}
                  rowKey={(p) => p.order.paymentOrderId}
                  emptyMessage="Chưa có giao dịch thanh toán nào cho các hóa đơn trong kỳ."
                />
              </section>
            </div>
          </>
        )
      )}
    </div>
  );
}
