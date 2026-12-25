import { useAuth } from '@/hooks/useAuth';
import { ManagementDashboardView } from '@/pages/dashboard/ManagementDashboardView';
import { ResidentDashboardView } from '@/pages/dashboard/ResidentDashboardView';

export function DashboardPage() {
  const { hasAnyRole } = useAuth();
  const isManagementStaff = hasAnyRole(['ADMIN', 'MANAGER', 'ACCOUNTANT']);

  return isManagementStaff ? <ManagementDashboardView /> : <ResidentDashboardView />;
}
