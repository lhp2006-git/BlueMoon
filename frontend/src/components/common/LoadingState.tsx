export function LoadingState({
  title = 'Đang tải dữ liệu...',
  description = 'Vui lòng chờ trong giây lát.',
}: {
  title?: string;
  description?: string;
}) {
  return (
    <div className="flex flex-col items-center justify-center rounded-xl border border-border bg-surface px-6 py-14 text-center">
      <div className="h-8 w-8 animate-spin rounded-full border-3 border-primary border-t-transparent" />
      <p className="mt-4 text-sm font-semibold text-heading">{title}</p>
      <p className="mt-1 text-xs text-muted">{description}</p>
    </div>
  );
}
