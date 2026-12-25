import { Link, useLocation } from 'react-router-dom';
import { ChevronRight, Home } from 'lucide-react';
import { ROUTE_LABELS } from '@/components/layout/navigation';

export function Breadcrumb() {
  const { pathname } = useLocation();
  const segments = pathname.split('/').filter(Boolean);

  if (segments.length === 0) {
    return null;
  }

  const crumbs = segments.map((segment, idx) => {
    const path = '/' + segments.slice(0, idx + 1).join('/');
    const label = ROUTE_LABELS[path] ?? decodeURIComponent(segment);
    return { path, label, isLast: idx === segments.length - 1 };
  });

  return (
    <nav aria-label="Breadcrumb" className="mb-4 flex items-center gap-1.5 text-xs text-muted">
      <Link
        to="/dashboard"
        className="inline-flex items-center gap-1 rounded px-1 py-0.5 transition-colors hover:text-primary"
      >
        <Home className="h-3.5 w-3.5" />
        <span>BlueMoon</span>
      </Link>
      {crumbs.map((crumb) => (
        <span key={crumb.path} className="inline-flex items-center gap-1.5">
          <ChevronRight className="h-3.5 w-3.5 text-muted/70" />
          {crumb.isLast ? (
            <span className="font-semibold text-primary">{crumb.label}</span>
          ) : (
            <Link to={crumb.path} className="transition-colors hover:text-primary">
              {crumb.label}
            </Link>
          )}
        </span>
      ))}
    </nav>
  );
}
