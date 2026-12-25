import { buildingService } from '@/services/buildingService';
import { residentService } from '@/services/residentService';
import { invoiceService } from '@/services/invoiceService';
import { paymentService } from '@/services/paymentService';
import type { Invoice, PaymentDetail } from '@/types/domain';
import type { PageResponse } from '@/types/api';

async function loadAllPages<T>(load: (page: number) => Promise<PageResponse<T>>): Promise<PageResponse<T>> {
  const first = await load(0);
  const content = [...first.content];
  for (let page = 1; page < first.totalPages; page++) {
    content.push(...(await load(page)).content);
  }
  return { ...first, content, last: true };
}

export interface MonthlyRevenuePoint {
  billingPeriod: string;
  label: string;
  collectedAmount: number;
  remainingAmount: number;
  invoiceCount: number;
}

export interface ManagementDashboardData {
  billingPeriod: string;
  totalBuildings: number;
  totalApartments: number;
  occupiedApartments: number;
  vacantApartments: number;
  totalResidents: number;
  periodInvoiceCount: number;
  totalCollected: number;
  totalUnpaidDebt: number;
  recentInvoices: Invoice[];
  recentPayments: PaymentDetail[];
  monthlyRevenue: MonthlyRevenuePoint[];
}

export interface ResidentDashboardData {
  billingPeriod: string;
  totalInvoicesInPeriod: number;
  totalPaidInPeriod: number;
  totalRemainingInPeriod: number;
  recentInvoices: Invoice[];
  recentPayments: PaymentDetail[];
}

export function getCurrentBillingPeriod(): string {
  const now = new Date();
  const year = now.getFullYear();
  const month = String(now.getMonth() + 1).padStart(2, '0');
  return `${year}-${month}-01`;
}

export function buildRecentBillingPeriods(endBillingPeriod: string, count: number): string[] {
  const [yearStr, monthStr] = endBillingPeriod.split('-');
  const endYear = Number(yearStr) || new Date().getFullYear();
  const endMonth = Number(monthStr) || new Date().getMonth() + 1;

  const periods: string[] = [];
  for (let offset = count - 1; offset >= 0; offset--) {
    const d = new Date(endYear, endMonth - 1 - offset, 1);
    const y = d.getFullYear();
    const m = String(d.getMonth() + 1).padStart(2, '0');
    periods.push(`${y}-${m}-01`);
  }
  return periods;
}

function formatMonthLabel(billingPeriod: string): string {
  const [year, month] = billingPeriod.split('-');
  return `${month}/${year}`;
}

async function fetchRecentPaymentsFromInvoices(invoices: Invoice[]): Promise<PaymentDetail[]> {
  const candidateInvoices = invoices.slice(0, 5);
  if (candidateInvoices.length === 0) {
    return [];
  }

  const results = await Promise.allSettled(
    candidateInvoices.map((inv) =>
      paymentService.listByInvoice(inv.invoiceId, {
        page: 0,
        size: 5,
        sortBy: 'createdAt',
        direction: 'DESC',
      })
    )
  );

  const payments: PaymentDetail[] = [];
  for (const res of results) {
    if (res.status === 'fulfilled') {
      payments.push(...res.value.content);
    }
  }

  return payments
    .sort((a, b) => new Date(b.order.createdAt).getTime() - new Date(a.order.createdAt).getTime())
    .slice(0, 8);
}

export const dashboardService = {
  async getManagementDashboard(
    billingPeriod: string,
    chartMonths: number
  ): Promise<ManagementDashboardData> {
    const [buildingsPage, residentsPage, periodInvoicesPage] = await Promise.all([
      loadAllPages(page => buildingService.list({ page, size: 100 })),
      residentService.list({ page: 0, size: 1 }),
      loadAllPages(page => invoiceService.list({
        billingPeriod,
        page,
        size: 100,
        sortBy: 'createdAt',
        direction: 'DESC',
      })),
    ]);

    const totalApartments = buildingsPage.content.reduce(
      (acc, building) => acc + building.totalApartments,
      0
    );
    const occupiedApartments = buildingsPage.content.reduce(
      (acc, building) => acc + building.occupiedApartments,
      0
    );
    const vacantApartments = buildingsPage.content.reduce(
      (acc, building) => acc + building.vacantApartments,
      0
    );

    const nonCancelledPeriodInvoices = periodInvoicesPage.content.filter(
      (inv) => inv.invoiceStatus !== 'CANCELLED'
    );
    const totalCollected = nonCancelledPeriodInvoices.reduce((acc, inv) => acc + inv.paidAmount, 0);
    const totalUnpaidDebt = nonCancelledPeriodInvoices.reduce(
      (acc, inv) => acc + inv.remainingAmount,
      0
    );

    const periods = buildRecentBillingPeriods(billingPeriod, chartMonths);
    const monthlyPages = await Promise.all(
      periods.map(async (period) => {
        if (period === billingPeriod) {
          return { period, page: periodInvoicesPage };
        }
        const page = await loadAllPages(page => invoiceService.list({
          billingPeriod: period,
          page,
          size: 100,
        }));
        return { period, page };
      })
    );

    const monthlyRevenue: MonthlyRevenuePoint[] = monthlyPages.map(({ period, page }) => {
      const valid = page.content.filter((inv) => inv.invoiceStatus !== 'CANCELLED');
      return {
        billingPeriod: period,
        label: formatMonthLabel(period),
        collectedAmount: valid.reduce((sum, inv) => sum + inv.paidAmount, 0),
        remainingAmount: valid.reduce((sum, inv) => sum + inv.remainingAmount, 0),
        invoiceCount: valid.length,
      };
    });

    const recentPayments = await fetchRecentPaymentsFromInvoices(periodInvoicesPage.content);

    return {
      billingPeriod,
      totalBuildings: buildingsPage.totalElements,
      totalApartments,
      occupiedApartments,
      vacantApartments,
      totalResidents: residentsPage.totalElements,
      periodInvoiceCount: periodInvoicesPage.totalElements,
      totalCollected,
      totalUnpaidDebt,
      recentInvoices: periodInvoicesPage.content.slice(0, 6),
      recentPayments,
      monthlyRevenue,
    };
  },

  async getResidentDashboard(billingPeriod: string): Promise<ResidentDashboardData> {
    const [periodInvoicesPage, latestInvoicesPage] = await Promise.all([
      loadAllPages(page => invoiceService.list({
        billingPeriod,
        page,
        size: 50,
        sortBy: 'createdAt',
        direction: 'DESC',
      })),
      invoiceService.list({
        page: 0,
        size: 6,
        sortBy: 'createdAt',
        direction: 'DESC',
      }),
    ]);

    const nonCancelled = periodInvoicesPage.content.filter(
      (inv) => inv.invoiceStatus !== 'CANCELLED'
    );
    const totalPaidInPeriod = nonCancelled.reduce((sum, inv) => sum + inv.paidAmount, 0);
    const totalRemainingInPeriod = nonCancelled.reduce((sum, inv) => sum + inv.remainingAmount, 0);
    const recentPayments = await fetchRecentPaymentsFromInvoices(latestInvoicesPage.content);

    return {
      billingPeriod,
      totalInvoicesInPeriod: periodInvoicesPage.totalElements,
      totalPaidInPeriod,
      totalRemainingInPeriod,
      recentInvoices: latestInvoicesPage.content,
      recentPayments,
    };
  },
};
