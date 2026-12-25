import { StatusBadge } from '@/components/common/StatusBadge';
import type { Invoice, InvoiceStatus } from '@/types/domain';

const STATUS_META: Record<InvoiceStatus, { label: string; tone: 'info' | 'warning' | 'success' | 'danger' }> = {
  ISSUED: { label: 'UNPAID (ISSUED)', tone: 'info' },
  PARTIAL: { label: 'PARTIAL', tone: 'warning' },
  PAID: { label: 'PAID', tone: 'success' },
  CANCELLED: { label: 'CANCELLED', tone: 'danger' },
};

export function isInvoiceOverdue(invoice: Pick<Invoice, 'dueDate' | 'remainingAmount' | 'invoiceStatus'>): boolean {
  if (invoice.invoiceStatus === 'PAID' || invoice.invoiceStatus === 'CANCELLED') {
    return false;
  }
  if (invoice.remainingAmount <= 0) {
    return false;
  }
  const todayIso = new Date().toISOString().slice(0, 10);
  return invoice.dueDate < todayIso;
}

export function InvoiceStatusBadge({
  status,
  overdue = false,
}: {
  status: InvoiceStatus;
  overdue?: boolean;
}) {
  const meta = STATUS_META[status];
  return (
    <div className="inline-flex flex-wrap items-center gap-1.5">
      <StatusBadge label={meta.label} tone={meta.tone} />
      {overdue && <StatusBadge label="QUÁ HẠN" tone="danger" />}
    </div>
  );
}
