import { Navigate, Outlet } from 'react-router-dom';
import { useAuth } from '@/hooks/useAuth';
import type { RoleCode } from '@/types/domain';

interface RoleBasedRouteProps {
  allowedRoles: RoleCode[];
}

/**
 * Enforces role-based page access on the frontend by checking authoritative roles
 * returned from GET /api/auth/me and redirecting unauthorized users to /forbidden.
 * Backend still independently enforces all permissions on every API call.
 */
export function RoleBasedRoute({ allowedRoles }: RoleBasedRouteProps) {
  const { hasAnyRole } = useAuth();

  if (!hasAnyRole(allowedRoles)) {
    return <Navigate to="/forbidden" replace />;
  }

  return <Outlet />;
}
