# BlueMoon — Frontend to Backend API Mapping

Tài liệu ánh xạ chi tiết từng trang giao diện Frontend (`frontend/src/pages/`), quyền truy cập (`ProtectedRoute` / `RoleBasedRoute`), service gọi API (`frontend/src/services/`), và endpoint Backend tương ứng.

---

## 1. Bảng ánh xạ Trang → Route → Quyền → API Backend

| Trang / Component | Route | Quyền truy cập | Service Frontend | API Backend sử dụng |
|---|---|---|---|---|
| `LoginPage` | `/login` | Public | `authService` | `POST /api/auth/login`, `GET /api/auth/me` |
| `Topbar` (Logout) | Toàn cục (đã đăng nhập) | Authenticated | `authService` | `POST /api/auth/logout` |
| `ProfilePage` | `/profile` | Authenticated | `authService` | `GET /api/auth/me` |
| `ChangePasswordPage` | `/change-password` | Authenticated | `authService` | `POST /api/auth/change-password` |
| `ForbiddenPage` | `/forbidden` | Authenticated | `useAuth` | *(Không gọi API — hiển thị lỗi 403)* |
| `SessionExpiredPage` | `/session-expired` | Public | `useAuth` | *(Không gọi API — xử lý token hết hạn 401)* |
| `DashboardPage` → `ManagementDashboardView` | `/dashboard` | `ADMIN`, `MANAGER`, `ACCOUNTANT` | `dashboardService` | `GET /api/buildings`, `GET /api/buildings/{id}/apartments`, `GET /api/residents`, `GET /api/invoices`, `GET /api/invoices/{id}/payments` |
| `DashboardPage` → `ResidentDashboardView` | `/dashboard` | `RESIDENT` | `dashboardService` | `GET /api/invoices`, `GET /api/invoices/{id}/payments` |
| `BuildingsPage` + `BuildingFormModal` | `/buildings` | `ADMIN`, `MANAGER`, `ACCOUNTANT` | `buildingService` | `GET /api/buildings`, `POST /api/buildings`, `PUT /api/buildings/{id}` |
| `BuildingDetailPage` | `/buildings/:id` | `ADMIN`, `MANAGER`, `ACCOUNTANT` | `buildingService`, `apartmentService` | `GET /api/buildings/{id}`, `PUT /api/buildings/{id}`, `GET /api/buildings/{buildingId}/apartments`, `POST /api/buildings/{buildingId}/apartments` |
| `ApartmentsPage` + `ApartmentFormModal` | `/apartments` | `ADMIN`, `MANAGER`, `ACCOUNTANT` | `buildingService`, `apartmentService` | `GET /api/buildings`, `GET /api/buildings/{buildingId}/apartments`, `POST /api/buildings/{buildingId}/apartments`, `PUT /api/apartments/{id}` |
| `ApartmentDetailPage` + `OwnershipFormModal` + `ApartmentResidentFormModal` | `/apartments/:id` | Authenticated *(Backend kiểm tra quyền căn hộ)* | `apartmentService`, `contractService` | `GET /api/apartments/{id}`, `PUT /api/apartments/{id}`, `PATCH /api/apartments/{id}/status`, `GET /api/apartments/{id}/ownerships`, `POST /api/apartments/{id}/ownerships`, `GET /api/apartments/{id}/residents`, `POST /api/apartments/{id}/residents`, `PATCH /api/apartments/{id}/residents/{arId}/move-out`, `GET /api/contracts` |
| `ResidentsPage` + `ResidentFormModal` | `/residents` | `ADMIN`, `MANAGER`, `ACCOUNTANT` | `residentService` | `GET /api/residents`, `POST /api/residents`, `PUT /api/residents/{id}` |
| `ResidentDetailPage` | `/residents/:id` | Authenticated *(RESIDENT chỉ xem được hồ sơ của mình)* | `residentService` | `GET /api/residents/{id}`, `PUT /api/residents/{id}`, `GET /api/residents/{id}/ownerships`, `GET /api/residents/{id}/residencies` |
| `ContractsPage` + `ContractFormModal` | `/contracts` | Authenticated *(Backend lọc theo tòa nhà/cư dân)* | `contractService` | `GET /api/contracts`, `POST /api/contracts`, `PUT /api/contracts/{id}` |
| `FeeTypesPage` + `FeeTypeFormModal` | `/fee-types` | `ADMIN`, `MANAGER`, `ACCOUNTANT` | `feeTypeService` | `GET /api/fee-types`, `POST /api/fee-types`, `PUT /api/fee-types/{id}` |
| `InvoicesPage` + `CreateInvoiceModal` | `/invoices` | Authenticated *(Backend lọc theo quyền)* | `invoiceService`, `feeTypeService` | `GET /api/invoices`, `POST /api/invoices`, `GET /api/apartments/{id}/invoices`, `GET /api/apartments/{id}/debt`, `GET /api/fee-types` |
| `InvoiceDetailPage` | `/invoices/:id` | Authenticated *(Backend kiểm tra quyền căn hộ)* | `invoiceService` | `GET /api/invoices/{id}`, `PATCH /api/invoices/{id}/cancel` |
| `PaymentsPage` | `/payments` | Authenticated *(chỉ hóa đơn có quyền truy cập)* | `invoiceService`, `paymentService` | `GET /api/invoices`, `GET /api/invoices/{id}`, `POST /api/payments`, `GET /api/invoices/{id}/payments` |
| `PaymentResultPage` | `/payments/result`, `/payments/:id` | Authenticated | `paymentService` | `GET /api/payments/{id}` *(không tự xác nhận từ query redirect)* |
| `UsersPage` | `/users` | `ADMIN` | `userAdminService` | `GET /api/admin/users`, `PATCH /api/admin/users/{id}/lock`, `PATCH /api/admin/users/{id}/unlock` |

---

## 2. Nguyên tắc tích hợp bảo mật đã tuân thủ
1. **Không tự tạo role giả ở Frontend:** Mọi quyền đều lấy từ `GET /api/auth/me`; `RoleBasedRoute` chỉ hỗ trợ UX, Backend kiểm tra quyền độc lập bằng `@PreAuthorize` và `AccessControlService`.
2. **Không tự tính hay gửi số tiền hóa đơn/thanh toán tùy ý từ Frontend:** Backend tính toàn bộ dòng phí, tổng tiền hóa đơn (`BigDecimal` `HALF_UP`), lưu snapshot và kiểm soát số dư thanh toán.
3. **Không xác nhận thanh toán theo URL redirect:** `PaymentResultPage` bỏ qua mọi query parameter từ cổng thanh toán và luôn gọi `GET /api/payments/{id}` để đọc trạng thái đã xác minh qua Webhook/IPN.
4. **Không lưu mật khẩu & không thu thập thông tin thẻ ngân hàng:** Token lưu trong `sessionStorage`, tự động chuyển `/session-expired` khi hết hạn hoặc nhận HTTP `401`.
