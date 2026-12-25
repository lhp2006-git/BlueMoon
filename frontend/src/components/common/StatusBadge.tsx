type BadgeTone = 'success' | 'warning' | 'danger' | 'info' | 'neutral';

interface StatusBadgeProps {
  label: string;
  tone?: BadgeTone;
}

const TONE_CLASSES: Record<BadgeTone, string> = {
  success: 'bg-success-bg text-success ring-success/25',
  warning: 'bg-warning-bg text-warning ring-warning/25',
  danger: 'bg-error-bg text-error ring-error/25',
  info: 'bg-info-bg text-info ring-info/25',
  neutral: 'bg-surface-muted text-muted ring-border',
};

const STATUS_TONE_MAP: Record<string, BadgeTone> = {
  ACTIVE: 'success',
  OCCUPIED: 'success',
  PAID: 'success',
  SUCCEEDED: 'success',
  PARTIAL: 'warning',
  PENDING: 'warning',
  UNPAID: 'warning',
  MAINTENANCE: 'warning',
  PROCESSING: 'info',
  ISSUED: 'info',
  VACANT: 'info',
  INACTIVE: 'neutral',
  TERMINATED: 'neutral',
  CANCELLED: 'danger',
  FAILED: 'danger',
  REJECTED: 'danger',
  LOCKED: 'danger',
  EXPIRED: 'danger',
  OVERDUE: 'danger',
};

export function StatusBadge({ label, tone }: StatusBadgeProps) {
  const resolvedTone = tone ?? STATUS_TONE_MAP[label.toUpperCase()] ?? 'neutral';
  return (
    <span
      className={`inline-flex items-center rounded-full px-2.5 py-0.5 text-xs font-medium ring-1 ring-inset ${TONE_CLASSES[resolvedTone]}`}
    >
      {label}
    </span>
  );
}
