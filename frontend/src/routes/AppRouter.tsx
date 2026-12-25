import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom';
import { MainLayout } from '@/components/layout/MainLayout';
import { ProtectedRoute } from '@/routes/ProtectedRoute';
import { RoleBasedRoute } from '@/routes/RoleBasedRoute';
import { LoginPage } from '@/pages/auth/LoginPage';
import { ProfilePage } from '@/pages/auth/ProfilePage';
import { ChangePasswordPage } from '@/pages/auth/ChangePasswordPage';
import { ForbiddenPage } from '@/pages/auth/ForbiddenPage';
import { SessionExpiredPage } from '@/pages/auth/SessionExpiredPage';
import { DashboardPage } from '@/pages/dashboard/DashboardPage';
import { BuildingsPage } from '@/pages/buildings/BuildingsPage';
import { BuildingDetailPage } from '@/pages/buildings/BuildingDetailPage';
import { ApartmentsPage } from '@/pages/apartments/ApartmentsPage';
import { ApartmentDetailPage } from '@/pages/apartments/ApartmentDetailPage';
import { ResidentsPage } from '@/pages/residents/ResidentsPage';
import { ResidentDetailPage } from '@/pages/residents/ResidentDetailPage';
import { ContractsPage } from '@/pages/contracts/ContractsPage';
import { FeeTypesPage } from '@/pages/fees/FeeTypesPage';
import { InvoicesPage } from '@/pages/invoices/InvoicesPage';
import { InvoiceDetailPage } from '@/pages/invoices/InvoiceDetailPage';
import { PaymentsPage } from '@/pages/payments/PaymentsPage';
import { PaymentResultPage } from '@/pages/payments/PaymentResultPage';
import { UsersPage } from '@/pages/users/UsersPage';
import { ParkingPage } from '@/pages/parking/ParkingPage';
import { FeedbackSurveysPage } from '@/pages/feedback/FeedbackSurveysPage';
import { VisitorsPage } from '@/pages/visitors/VisitorsPage';
import { ParcelsPage } from '@/pages/parcels/ParcelsPage';

export function AppRouter() {
  return (
    <BrowserRouter>
      <Routes>
        <Route path="/login" element={<LoginPage />} />
        <Route path="/session-expired" element={<SessionExpiredPage />} />

        <Route element={<ProtectedRoute />}>
          <Route element={<MainLayout />}>
            <Route path="/" element={<Navigate to="/dashboard" replace />} />
            <Route path="/dashboard" element={<DashboardPage />} />
            <Route path="/profile" element={<ProfilePage />} />
            <Route path="/change-password" element={<ChangePasswordPage />} />
            <Route path="/forbidden" element={<ForbiddenPage />} />

            <Route path="/apartments/:id" element={<ApartmentDetailPage />} />
            <Route path="/residents/:id" element={<ResidentDetailPage />} />
            <Route path="/contracts" element={<ContractsPage />} />
            <Route path="/invoices" element={<InvoicesPage />} />
            <Route path="/invoices/:id" element={<InvoiceDetailPage />} />
            <Route path="/payments" element={<PaymentsPage />} />
            <Route path="/payments/result" element={<PaymentResultPage />} />
            <Route path="/payments/:id" element={<PaymentResultPage />} />
            <Route path="/parking" element={<ParkingPage />} />
            <Route path="/feedback-surveys" element={<FeedbackSurveysPage />} />
            <Route path="/visitors" element={<VisitorsPage />} />
            <Route element={<RoleBasedRoute allowedRoles={['ADMIN', 'MANAGER', 'ACCOUNTANT']} />}>
              <Route path="/parcels" element={<ParcelsPage />} />
            </Route>
            <Route element={<RoleBasedRoute allowedRoles={['RESIDENT']} />}>
              <Route path="/my-parcels" element={<ParcelsPage myOnly />} />
            </Route>

            <Route element={<RoleBasedRoute allowedRoles={['ADMIN', 'MANAGER', 'ACCOUNTANT']} />}>
              <Route path="/buildings" element={<BuildingsPage />} />
              <Route path="/buildings/:id" element={<BuildingDetailPage />} />
              <Route path="/apartments" element={<ApartmentsPage />} />
              <Route path="/residents" element={<ResidentsPage />} />
              <Route path="/fee-types" element={<FeeTypesPage />} />
            </Route>

            <Route element={<RoleBasedRoute allowedRoles={['ADMIN']} />}>
              <Route path="/users" element={<UsersPage />} />
            </Route>
          </Route>
        </Route>

        <Route path="*" element={<Navigate to="/dashboard" replace />} />
      </Routes>
    </BrowserRouter>
  );
}
