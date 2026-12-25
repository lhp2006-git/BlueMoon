import type { ReactNode } from 'react';

interface StatCardProps {
  title: string;
  value: string;
  subtitle?: string;
  icon: ReactNode;
  accentClass?: string;
}

export function StatCard({
  title,
  value,
  subtitle,
  icon,
  accentClass = 'bg-primary-light text-primary',
}: StatCardProps) {
  return (
    <div className="rounded-xl border border-border bg-surface p-5 shadow-xs transition-shadow hover:shadow-sm">
      <div className="flex items-start justify-between gap-4">
        <div className="min-w-0">
          <p className="text-xs font-medium uppercase tracking-wide text-muted">{title}</p>
          <p className="mt-2 truncate text-2xl font-bold text-heading">{value}</p>
          {subtitle && <p className="mt-1 text-xs text-muted">{subtitle}</p>}
        </div>
        <div className={`flex h-11 w-11 shrink-0 items-center justify-center rounded-lg ${accentClass}`}>
          {icon}
        </div>
      </div>
    </div>
  );
}
