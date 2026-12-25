import { Link, NavLink } from 'react-router-dom';
import { PanelLeftClose, PanelLeftOpen, UserCircle2, X } from 'lucide-react';
import logoUrl from '@/assets/bluemoon-logo.svg';
import {
  NAV_GROUP_LABELS,
  NAV_GROUP_ORDER,
  SIDEBAR_NAV_ITEMS,
} from '@/components/layout/navigation';
import { useAuth } from '@/hooks/useAuth';

interface SidebarProps {
  isMobileOpen: boolean;
  isCollapsed: boolean;
  onCloseMobile: () => void;
  onToggleCollapse: () => void;
}

export function Sidebar({
  isMobileOpen,
  isCollapsed,
  onCloseMobile,
  onToggleCollapse,
}: SidebarProps) {
  const { user, hasAnyRole } = useAuth();

  const visibleItems = SIDEBAR_NAV_ITEMS.filter((item) => hasAnyRole(item.allowedRoles));
  const groupedSections = NAV_GROUP_ORDER.map((groupKey) => ({
    key: groupKey,
    label: NAV_GROUP_LABELS[groupKey],
    items: visibleItems.filter((item) => item.group === groupKey),
  })).filter((section) => section.items.length > 0);

  const primaryRole = user?.roles[0] ?? user?.buildingRoles[0]?.roleCode ?? 'USER';

  return (
    <>
      {isMobileOpen && (
        <div
          className="fixed inset-0 z-30 bg-heading/45 backdrop-blur-[1px] lg:hidden"
          onClick={onCloseMobile}
          aria-hidden="true"
        />
      )}

      <aside
        className={`fixed inset-y-0 left-0 z-40 flex flex-col border-r border-primary-dark/50 bg-sidebar text-sidebar-text transition-all duration-200 lg:static lg:translate-x-0 ${
          isMobileOpen ? 'translate-x-0' : '-translate-x-full'
        } ${isCollapsed ? 'lg:w-20' : 'lg:w-64'} w-64`}
      >
        <div className="flex h-16 items-center justify-between border-b border-white/10 px-4">
          <div
            className={`flex items-center gap-3 overflow-hidden ${isCollapsed ? 'lg:justify-center' : ''}`}
          >
            <img
              src={logoUrl}
              alt="BlueMoon"
              className="h-9 w-9 shrink-0 rounded-lg ring-1 ring-white/15"
            />
            {!isCollapsed && (
              <div className="min-w-0">
                <p className="truncate text-base font-bold tracking-tight text-sidebar-text">
                  BlueMoon
                </p>
                <p className="truncate text-[11px] text-sidebar-muted">Property Management</p>
              </div>
            )}
          </div>
          <button
            type="button"
            onClick={onCloseMobile}
            className="rounded-lg p-1.5 text-sidebar-muted transition-colors hover:bg-sidebar-hover hover:text-sidebar-text focus:outline-none focus:ring-2 focus:ring-accent/60 lg:hidden"
            aria-label="Đóng menu"
          >
            <X className="h-5 w-5" />
          </button>
        </div>

        <nav aria-label="Điều hướng chính" className="flex-1 space-y-5 overflow-y-auto px-3 py-4">
          {groupedSections.map((section) => (
            <div key={section.key} className="space-y-1">
              {!isCollapsed && (
                <p className="px-3 pb-1 text-[11px] font-semibold uppercase tracking-wider text-sidebar-muted/80">
                  {section.label}
                </p>
              )}
              {section.items.map(({ to, label, icon: Icon }) => (
                <NavLink
                  key={to}
                  to={to}
                  title={isCollapsed ? label : undefined}
                  onClick={onCloseMobile}
                  className={({ isActive }) =>
                    `group relative flex items-center gap-3 rounded-lg px-3 py-2.5 text-sm font-medium transition-colors focus:outline-none focus:ring-2 focus:ring-accent/50 ${
                      isCollapsed ? 'lg:justify-center lg:px-2' : ''
                    } ${
                      isActive
                        ? 'bg-primary text-sidebar-text shadow-xs'
                        : 'text-sidebar-muted hover:bg-sidebar-hover hover:text-sidebar-text'
                    }`
                  }
                >
                  {({ isActive }) => (
                    <>
                      {isActive && (
                        <span
                          aria-hidden="true"
                          className="absolute inset-y-2 left-0 w-1 rounded-r-full bg-accent"
                        />
                      )}
                      <Icon
                        className={`h-4.5 w-4.5 shrink-0 transition-colors ${
                          isActive
                            ? 'text-accent'
                            : 'text-sidebar-muted group-hover:text-sidebar-text'
                        }`}
                      />
                      <span className={isCollapsed ? 'lg:hidden' : 'truncate'}>{label}</span>
                    </>
                  )}
                </NavLink>
              ))}
            </div>
          ))}
        </nav>

        <div className="border-t border-white/10 p-3">
          {user && !isCollapsed && (
            <Link
              to="/profile"
              onClick={onCloseMobile}
              className="mb-2 flex items-center gap-2.5 rounded-lg bg-white/5 px-3 py-2 transition-colors hover:bg-sidebar-hover"
            >
              <UserCircle2 className="h-7 w-7 shrink-0 text-accent" />
              <div className="min-w-0 flex-1 leading-tight">
                <p className="truncate text-xs font-semibold text-sidebar-text">{user.fullName}</p>
                <p className="truncate text-[11px] text-sidebar-muted">{primaryRole}</p>
              </div>
            </Link>
          )}

          <button
            type="button"
            onClick={onToggleCollapse}
            className={`hidden w-full items-center gap-2 rounded-lg px-3 py-2 text-xs font-medium text-sidebar-muted transition-colors hover:bg-sidebar-hover hover:text-sidebar-text focus:outline-none focus:ring-2 focus:ring-accent/50 lg:flex ${
              isCollapsed ? 'justify-center px-2' : ''
            }`}
            aria-label={isCollapsed ? 'Mở rộng thanh bên' : 'Thu gọn thanh bên'}
          >
            {isCollapsed ? (
              <PanelLeftOpen className="h-4 w-4" />
            ) : (
              <>
                <PanelLeftClose className="h-4 w-4" />
                <span>Thu gọn menu</span>
              </>
            )}
          </button>
        </div>
      </aside>
    </>
  );
}
