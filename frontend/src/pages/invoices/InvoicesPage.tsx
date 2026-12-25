import { useCallback, useEffect, useMemo, useState } from 'react';
import { Link } from 'react-router-dom';
import { AlertTriangle, Eye, Plus, Search, Wallet } from 'lucide-react';
import { PageHeader } from '@/components/common/PageHeader';
import { Button } from '@/components/common/Button';
import { ErrorState } from '@/components/common/ErrorState';
import { DataTable, type TableColumn } from '@/components/tables/DataTable';
import { INPUT_CLASS } from '@/components/forms/FormField';
import { InvoiceStatusBadge, isInvoiceOverdue } from '@/pages/invoices/InvoiceStatusBadge';
import { CreateInvoiceModal, type CreateInvoiceFormValues } from '@/pages/invoices/CreateInvoiceModal';
import { invoiceService } from '@/services/invoiceService';
import { ApiClientError } from '@/services/apiClient';
import { useAuth } from '@/hooks/useAuth';
import { useToast } from '@/hooks/useToast';
import type { ApartmentDebt, Invoice, InvoiceStatus } from '@/types/domain';
import { formatCurrency, formatDate } from '@/utils/format';

export function InvoicesPage() {
  const { hasAnyRole } = useAuth();
  const { showToast } = useToast();

  const [invoices, setInvoices] = useState<Invoice[]>([]);
  const [searchKeyword, setSearchKeyword] = useState('');
  const [apartmentIdInput, setApartmentIdInput] = useState('');
  const [billingMonth, setBillingMonth] = useState('');
  const [statusFilter, setStatusFilter] = useState<InvoiceStatus | ''>('');
  const [overdueOnly, setOverdueOnly] = useState(false);
  const [apartmentDebt, setApartmentDebt] = useState<ApartmentDebt | null>(null);
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(1);
  const [totalElements, setTotalElements] = useState(0);
  const [isLoading, setIsLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [createOpen, setCreateOpen] = useState(false);

  const canCreate = hasAnyRole(['ADMIN', 'MANAGER', 'ACCOUNTANT']);

  const loadInvoices = useCallback(
    async (
      targetPage: number,
      aptIdStr: string,
      monthStr: string,
      status: InvoiceStatus | ''
    ) => {
      setIsLoading(true);
      setError(null);
      try {
        const parsedAptId = aptIdStr.trim() ? Number(aptIdStr) : undefined;
        const billingPeriod = monthStr.trim() ? `${monthStr}-01` : undefined;

        const [invPage, debtRes] = await Promise.all([
          parsedAptId && parsedAptId > 0
            ? invoiceService.listByApartment(parsedAptId, {
                page: targetPage,
                size: 10,
                billingPeriod,
                status: status || undefined,
              })
            : invoiceService.list({
                page: targetPage,
                size: 10,
                billingPeriod,
                status: status || undefined,
              }),
          parsedAptId && parsedAptId > 0
            ? invoiceService.getApartmentDebt(parsedAptId).catch(() => null)
            : Promise.resolve(null),
        ]);

        setInvoices(invPage.content);
        setPage(invPage.page);
        setTotalPages(invPage.totalPages);
        setTotalElements(invPage.totalElements);
        setApartmentDebt(debtRes);
      } catch (err) {
        setError(err instanceof ApiClientError ? err.message : 'Không thể tải danh sách hóa đơn');
      } finally {
        setIsLoading(false);
      }
    },
    []
  );

  useEffect(() => {
    void loadInvoices(0, apartmentIdInput, billingMonth, statusFilter);
  }, [billingMonth, statusFilter, loadInvoices]); // eslint-disable-line react-hooks/exhaustive-deps

  const displayedInvoices = useMemo(() => {
    const q = searchKeyword.trim().toLowerCase();
    return invoices.filter((inv) => {
      const matchSearch = !q || inv.invoiceNumber.toLowerCase().includes(q);
      const matchOverdue = !overdueOnly || isInvoiceOverdue(inv);
      return matchSearch && matchOverdue;
    });
  }, [invoices, searchKeyword, overdueOnly]);

  const handleCreateInvoice = async (values: CreateInvoiceFormValues) => {
    try {
      const created = await invoiceService.create({
        apartmentId: values.apartmentId,
        invoiceNumber: values.invoiceNumber,
        billingPeriod: `${values.billingMonth}-01`,
        issueDate: values.issueDate,
        dueDate: values.dueDate,
        notes: values.notes || null,
        details: values.details.map((d) => ({
          feeTypeId: d.feeTypeId,
          quantity: d.quantity,
          description: d.description || null,
        })),
      });
      showToast({
        tone: 'success',
        title: `Đã phát hành hóa đơn ${created.invoiceNumber}`,
        description: `Tổng tiền hóa đơn: ${formatCurrency(created.totalAmount)}`,
      });
      await loadInvoices(0, apartmentIdInput, billingMonth, statusFilter);
    } catch (err) {
      showToast({
        tone: 'error',
        title: 'Phát hành hóa đơn thất bại',
        description: err instanceof ApiClientError ? err.message : 'Vui lòng kiểm tra lại dữ liệu',
      });
      throw err;
    }
  };

  const columns: TableColumn<Invoice>[] = [
    {
      key: 'number',
      header: 'Số hóa đơn',
      render: (inv) => (
        <Link
          to={`/invoices/${inv.invoiceId}`}
          className="font-semibold text-primary hover:text-primary-dark hover:underline"
        >
          {inv.invoiceNumber}
        </Link>
      ),
    },
    {
      key: 'apartment',
      header: 'Căn hộ',
      render: (inv) => (
        <Link to={`/apartments/${inv.apartmentId}`} className="text-body hover:text-primary">
          #{inv.apartmentId}
        </Link>
      ),
    },
    { key: 'period', header: 'Kỳ thu', render: (inv) => formatDate(inv.billingPeriod) },
    { key: 'dueDate', header: 'Hạn TT', render: (inv) => formatDate(inv.dueDate) },
    { key: 'total', header: 'Tổng tiền', render: (inv) => formatCurrency(inv.totalAmount) },
    { key: 'paid', header: 'Đã thu', render: (inv) => formatCurrency(inv.paidAmount) },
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
      render: (inv) => (
        <InvoiceStatusBadge status={inv.invoiceStatus} overdue={isInvoiceOverdue(inv)} />
      ),
    },
    {
      key: 'actions',
      header: 'Thao tác',
      render: (inv) => (
        <div className="flex items-center gap-1.5">
          <Link to={`/invoices/${inv.invoiceId}`}>
            <Button size="sm" variant="outline">
              <Eye className="h-3.5 w-3.5" />
              Chi tiết
            </Button>
          </Link>
          {inv.remainingAmount > 0 && inv.invoiceStatus !== 'CANCELLED' && (
            <Link to={`/payments?invoiceId=${inv.invoiceId}`}>
              <Button size="sm" variant="ghost">
                Thanh toán
              </Button>
            </Link>
          )}
        </div>
      ),
    },
  ];

  return (
    <div>
      <PageHeader
        title="Quản lý Hóa đơn & Công nợ"
        description="Phát hành hóa đơn theo kỳ, lọc trạng thái, theo dõi hóa đơn quá hạn và tra cứu công nợ căn hộ."
        actions={
          canCreate && (
            <Button onClick={() => setCreateOpen(true)}>
              <Plus className="h-4 w-4" />
              Tạo hóa đơn
            </Button>
          )
        }
      />

      <form
        onSubmit={(e) => {
          e.preventDefault();
          void loadInvoices(0, apartmentIdInput, billingMonth, statusFilter);
        }}
        className="mb-4 grid grid-cols-1 gap-3 rounded-xl border border-border bg-surface p-4 sm:grid-cols-2 lg:grid-cols-6"
      >
        <div className="relative">
          <Search className="pointer-events-none absolute left-3 top-2.5 h-4 w-4 text-muted" />
          <input
            type="text"
            value={searchKeyword}
            onChange={(e) => setSearchKeyword(e.target.value)}
            placeholder="Tìm số hóa đơn..."
            className={`${INPUT_CLASS} pl-9`}
          />
        </div>

        <input
          type="number"
          min={1}
          value={apartmentIdInput}
          onChange={(e) => setApartmentIdInput(e.target.value)}
          placeholder="Mã căn hộ (xem công nợ)"
          className={INPUT_CLASS}
        />

        <input
          type="month"
          aria-label="Lọc theo kỳ"
          value={billingMonth}
          onChange={(e) => setBillingMonth(e.target.value)}
          className={INPUT_CLASS}
        />

        <select
          aria-label="Lọc trạng thái hóa đơn"
          className={INPUT_CLASS}
          value={statusFilter}
          onChange={(e) => setStatusFilter(e.target.value as InvoiceStatus | '')}
        >
          <option value="">Tất cả trạng thái</option>
          <option value="ISSUED">UNPAID / ISSUED</option>
          <option value="PARTIAL">PARTIAL (Một phần)</option>
          <option value="PAID">PAID (Đã thanh toán)</option>
          <option value="CANCELLED">CANCELLED (Đã hủy)</option>
        </select>

        <label className="flex items-center gap-2 rounded-lg border border-border bg-surface px-3 py-2 text-xs font-medium text-body">
          <input
            type="checkbox"
            checked={overdueOnly}
            onChange={(e) => setOverdueOnly(e.target.checked)}
            className="h-4 w-4 rounded border-border accent-primary"
          />
          <AlertTriangle className="h-3.5 w-3.5 text-error" />
          <span>Chỉ quá hạn</span>
        </label>

        <Button type="submit" variant="secondary">
          Tra cứu
        </Button>
      </form>

      {apartmentDebt && (
        <section className="mb-4 rounded-xl border border-primary/25 bg-primary-light/65 p-4">
          <div className="mb-3 flex items-center gap-2 text-sm font-semibold text-heading">
            <Wallet className="h-4 w-4 text-primary" />
            Tổng hợp công nợ Căn hộ #{apartmentDebt.apartmentId}
          </div>
          <div className="grid grid-cols-2 gap-3 sm:grid-cols-4">
            <div className="rounded-lg border border-border bg-surface p-3 shadow-2xs">
              <p className="text-xs text-muted">Tổng đã phát hành</p>
              <p className="mt-1 text-sm font-bold text-heading">
                {formatCurrency(apartmentDebt.totalInvoicedAmount)}
              </p>
            </div>
            <div className="rounded-lg border border-success/20 bg-success-bg p-3 shadow-2xs">
              <p className="text-xs text-success">Đã thanh toán xác nhận</p>
              <p className="mt-1 text-sm font-bold text-success">
                {formatCurrency(apartmentDebt.totalConfirmedPaidAmount)}
              </p>
            </div>
            <div className="rounded-lg border border-warning/20 bg-warning-bg p-3 shadow-2xs">
              <p className="text-xs text-warning">Tổng công nợ còn lại</p>
              <p className="mt-1 text-sm font-bold text-warning">
                {formatCurrency(apartmentDebt.totalRemainingDebt)}
              </p>
            </div>
            <div className="rounded-lg border border-error/20 bg-error-bg p-3 shadow-2xs">
              <p className="text-xs text-error">
                Quá hạn ({apartmentDebt.overdueInvoiceCount} hóa đơn)
              </p>
              <p className="mt-1 text-sm font-bold text-error">
                {formatCurrency(apartmentDebt.overdueDebtAmount)}
              </p>
            </div>
          </div>
        </section>
      )}

      {error ? (
        <ErrorState
          message={error}
          onRetry={() => void loadInvoices(page, apartmentIdInput, billingMonth, statusFilter)}
        />
      ) : (
        <DataTable
          columns={columns}
          data={displayedInvoices}
          rowKey={(inv) => inv.invoiceId}
          isLoading={isLoading}
          page={page}
          totalPages={totalPages}
          totalElements={totalElements}
          onPageChange={(next) => void loadInvoices(next, apartmentIdInput, billingMonth, statusFilter)}
          emptyMessage={
            overdueOnly
              ? 'Không có hóa đơn nào đang quá hạn.'
              : 'Không có hóa đơn phù hợp bộ lọc.'
          }
        />
      )}

      <CreateInvoiceModal
        isOpen={createOpen}
        onSubmit={handleCreateInvoice}
        onClose={() => setCreateOpen(false)}
      />
    </div>
  );
}
