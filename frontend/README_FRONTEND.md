# BlueMoon Frontend — Hướng dẫn Cài đặt, Chạy & Kiểm thử

Ứng dụng web quản lý chung cư **BlueMoon** xây dựng bằng **React 19 + TypeScript (strict) + Vite 6 + React Router v7 + Axios + Tailwind CSS v4 + React Hook Form + Zod**.

---

## 1. Yêu cầu môi trường
- **Node.js:** v20+ (đã kiểm thử với Node v24 LTS)
- **npm:** v10+
- **Backend BlueMoon** đang chạy tại `http://localhost:8080` (xem [docs/BACKEND_SETUP.md](../docs/BACKEND_SETUP.md)).

---

## 2. Cấu trúc thư mục

```text
frontend/src/
├── assets/          # Logo SVG & tài nguyên tĩnh
├── components/
│   ├── common/      # Button, StatusBadge, StatCard, PageHeader, Alert, LoadingState, EmptyState, ErrorState, ConfirmDialog, ErrorBoundary, ToastContainer
│   ├── forms/       # FormField và class input thống nhất
│   ├── layout/      # MainLayout, Sidebar (thu gọn được, lọc theo role), Topbar, Breadcrumb, navigation.ts
│   └── tables/      # DataTable generic kèm phân trang, LoadingState và EmptyState
├── contexts/        # AuthContext (JWT sessionStorage, expiry timer, /api/auth/me), ToastContext
├── hooks/           # useAuth, useToast
├── pages/
│   ├── auth/        # LoginPage, ProfilePage, ChangePasswordPage, ForbiddenPage, SessionExpiredPage
│   ├── dashboard/   # DashboardPage, ManagementDashboardView, ResidentDashboardView, MonthlyRevenueChart
│   ├── buildings/   # BuildingsPage, BuildingDetailPage, BuildingFormModal
│   ├── apartments/  # ApartmentsPage, ApartmentDetailPage, ApartmentFormModal, OwnershipFormModal, ApartmentResidentFormModal
│   ├── residents/   # ResidentsPage, ResidentDetailPage, ResidentFormModal
│   ├── contracts/   # ContractsPage, ContractFormModal
│   ├── fees/        # FeeTypesPage, FeeTypeFormModal
│   ├── invoices/    # InvoicesPage, InvoiceDetailPage, CreateInvoiceModal, InvoiceStatusBadge
│   ├── payments/    # PaymentsPage, PaymentResultPage
│   └── users/       # UsersPage
├── routes/          # AppRouter, ProtectedRoute, RoleBasedRoute
├── services/        # apiClient (Axios) & toàn bộ domain API services
├── types/           # Kiểu TypeScript strict (api.ts, domain.ts)
└── utils/           # env.ts (VITE_API_BASE_URL), format.ts (tiền tệ VND, ngày giờ)
```

---

## 3. Cấu hình biến môi trường

```powershell
cd frontend
Copy-Item .env.example .env
```

Nội dung `frontend/.env`:
```env
VITE_API_BASE_URL=http://localhost:8080
VITE_APP_NAME=BlueMoon Apartment Management
```

---

## 4. Cài đặt, Chạy & Build

```powershell
cd frontend

# Cài đặt thư viện
npm install

# Khởi chạy môi trường dev (mặc định http://localhost:5173)
npm run dev

# Kiểm tra TypeScript strict
npm run typecheck

# Build production (chạy tsc -b && vite build)
npm run build

# Xem trước bản build production
npm run preview
```

---

## 5. Tài liệu ánh xạ API
Xem chi tiết từng trang gọi API nào tại [docs/FRONTEND_API_MAPPING.md](../docs/FRONTEND_API_MAPPING.md).
