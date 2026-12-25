import { BarChart3 } from 'lucide-react';
import { EmptyState } from '@/components/common/EmptyState';
import type { MonthlyRevenuePoint } from '@/services/dashboardService';
import { formatCurrency } from '@/utils/format';

interface MonthlyRevenueChartProps {
  points: MonthlyRevenuePoint[];
}

export function MonthlyRevenueChart({ points }: MonthlyRevenueChartProps) {
  const maxValue = points.reduce(
    (max, p) => Math.max(max, p.collectedAmount + p.remainingAmount),
    0
  );

  return (
    <section className="rounded-xl border border-border bg-surface p-5 shadow-xs">
      <div className="mb-4 flex flex-col gap-2 sm:flex-row sm:items-center sm:justify-between">
        <div>
          <h2 className="text-base font-semibold text-heading">Biểu đồ doanh thu theo tháng</h2>
          <p className="text-xs text-muted">
            Tổng hợp từ dữ liệu hóa đơn thực tế trên hệ thống (đã thu vs. công nợ còn lại).
          </p>
        </div>
        <div className="flex items-center gap-4 text-xs text-body">
          <span className="inline-flex items-center gap-1.5">
            <span className="h-2.5 w-2.5 rounded-sm bg-primary" />
            Đã thu
          </span>
          <span className="inline-flex items-center gap-1.5">
            <span className="h-2.5 w-2.5 rounded-sm bg-accent" />
            Chưa thanh toán
          </span>
        </div>
      </div>

      {maxValue === 0 ? (
        <EmptyState
          icon={<BarChart3 className="h-6 w-6" />}
          title="Chưa có doanh thu trong khoảng thời gian đã chọn"
          description="Biểu đồ sẽ tự động cập nhật khi có hóa đơn phát hành trong các kỳ tương ứng."
        />
      ) : (
        <div className="overflow-x-auto">
          <div className="flex h-60 min-w-[420px] items-end gap-3 border-b border-border px-2 pt-6 pb-2">
            {points.map((point) => {
              const total = point.collectedAmount + point.remainingAmount;
              const collectedPct = Math.round((point.collectedAmount / maxValue) * 100);
              const remainingPct = Math.round((point.remainingAmount / maxValue) * 100);

              return (
                <div
                  key={point.billingPeriod}
                  className="group relative flex h-full flex-1 flex-col items-center justify-end"
                >
                  <div className="pointer-events-none absolute -top-2 z-10 hidden w-48 rounded-lg border border-white/15 bg-sidebar p-2.5 text-[11px] text-sidebar-text shadow-lg group-hover:block">
                    <p className="font-semibold text-white">Kỳ {point.label}</p>
                    <p className="mt-1 text-success-bg">
                      Đã thu: {formatCurrency(point.collectedAmount)}
                    </p>
                    <p className="text-accent">
                      Còn nợ: {formatCurrency(point.remainingAmount)}
                    </p>
                    <p className="text-sidebar-muted">Số hóa đơn: {point.invoiceCount}</p>
                  </div>

                  <div className="flex h-full w-full max-w-12 flex-col justify-end gap-0.5">
                    {point.remainingAmount > 0 && (
                      <div
                        style={{ height: `${Math.max(remainingPct, 4)}%` }}
                        className="w-full rounded-t bg-accent transition-all group-hover:bg-warning"
                      />
                    )}
                    {point.collectedAmount > 0 && (
                      <div
                        style={{ height: `${Math.max(collectedPct, 4)}%` }}
                        className={`w-full bg-primary transition-all group-hover:bg-primary-dark ${
                          point.remainingAmount === 0 ? 'rounded-t' : ''
                        }`}
                      />
                    )}
                    {total === 0 && <div className="h-1 w-full rounded bg-border" />}
                  </div>

                  <span className="mt-2 text-[11px] font-medium text-muted">{point.label}</span>
                </div>
              );
            })}
          </div>
        </div>
      )}
    </section>
  );
}
