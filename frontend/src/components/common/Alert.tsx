import { AlertCircle, AlertTriangle, CheckCircle2, Info } from 'lucide-react';

type AlertTone = 'error' | 'success' | 'warning' | 'info';

interface AlertProps {
  tone?: AlertTone;
  message: string;
}

const STYLES: Record<AlertTone, string> = {
  error: 'border-error/25 bg-error-bg text-error',
  success: 'border-success/25 bg-success-bg text-success',
  warning: 'border-warning/25 bg-warning-bg text-warning',
  info: 'border-info/25 bg-info-bg text-info',
};

export function Alert({ tone = 'info', message }: AlertProps) {
  const Icon =
    tone === 'error'
      ? AlertCircle
      : tone === 'success'
        ? CheckCircle2
        : tone === 'warning'
          ? AlertTriangle
          : Info;
  return (
    <div
      role="alert"
      className={`flex items-start gap-2.5 rounded-lg border px-4 py-3 text-sm ${STYLES[tone]}`}
    >
      <Icon className="mt-0.5 h-4 w-4 shrink-0" />
      <span>{message}</span>
    </div>
  );
}
