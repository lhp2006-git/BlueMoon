# BlueMoon Backend — API Documentation

## 1. Quy ước chung

- **Base URL (Local):** `http://localhost:8080`
- **Authentication:** Bearer JWT (`Authorization: Bearer <accessToken>`). Ngoại lệ công khai:
  - `POST /api/auth/login`
  - `POST /api/payments/webhook/{provider}` (xác thực bằng chữ ký HMAC của cổng thanh toán)
  - `GET /api/payments/return/{provider}` (chỉ đọc trạng thái, không xác nhận thanh toán)
  - `GET /actuator/health`, `GET /actuator/info`
- **Response Envelope (`ApiResponse<T>`):**
  ```json
  {
    "success": true,
    "message": "Request successful",
    "data": {},
    "timestamp": "2026-12-17T05:00:00Z"
  }
  ```
- **Error Response:**
  ```json
  {
    "success": false,
    "code": "VALIDATION_ERROR",
    "message": "Validation failed",
    "errors": [{ "field": "ownershipShare", "message": "Ownership share must not exceed 100" }],
    "timestamp": "2026-12-17T05:00:00Z"
  }
  ```
- **Pagination (`PageResponse<T>`):**
  - Query params: `page` (mặc định `0`), `size` (mặc định `20`, tối đa `100`), `sortBy` (whitelist theo từng API), `direction` (`ASC` | `DESC`).
  - Body: `{ "content": [...], "page": 0, "size": 20, "totalElements": 1, "totalPages": 1, "first": true, "last": true }`.

---

## 2. Danh sách API theo Module

### 2.1. Authentication (`/api/auth`)
| Method | Endpoint | Roles | Mô tả |
|---|---|---|---|
| `POST` | `/api/auth/login` | Public | Đăng nhập, nhận `accessToken` + `refreshToken` |
| `POST` | `/api/auth/logout` | Authenticated | Thu hồi token hiện tại |
| `GET` | `/api/auth/me` | Authenticated | Thông tin người dùng hiện tại, global roles và building roles |
| `POST` | `/api/auth/change-password` | Authenticated | Đổi mật khẩu |

### 2.2. Admin Users (`/api/admin/users`)
| Method | Endpoint | Roles | Mô tả |
|---|---|---|---|
| `GET` | `/api/admin/users` | `ADMIN` | Danh sách tài khoản (phân trang) |
| `POST` | `/api/admin/users` | `ADMIN` | Tạo tài khoản mới |
| `PATCH` | `/api/admin/users/{userId}/lock` | `ADMIN` | Khóa tài khoản |
| `PATCH` | `/api/admin/users/{userId}/unlock` | `ADMIN` | Mở khóa tài khoản |
| `POST` | `/api/admin/users/{userId}/roles` | `ADMIN` | Gán global role |
| `DELETE` | `/api/admin/users/{userId}/roles/{roleCode}` | `ADMIN` | Thu hồi global role |
| `POST` | `/api/admin/users/{userId}/building-roles` | `ADMIN` | Gán vai trò `MANAGER`/`ACCOUNTANT` cho tòa nhà |
| `DELETE` | `/api/admin/users/{userId}/building-roles/{buildingId}/{roleCode}` | `ADMIN` | Thu hồi vai trò theo tòa nhà |

### 2.3. Buildings & Apartments
| Method | Endpoint | Roles | Mô tả |
|---|---|---|---|
| `GET` | `/api/buildings` | `ADMIN`, `MANAGER`, `ACCOUNTANT` | Danh sách tòa nhà theo phạm vi quyền |
| `POST` | `/api/buildings` | `ADMIN` | Tạo tòa nhà |
| `GET` | `/api/buildings/{id}` | `ADMIN`, `MANAGER`, `ACCOUNTANT` | Chi tiết tòa nhà |
| `PUT` | `/api/buildings/{id}` | `ADMIN`, `MANAGER` | Cập nhật tòa nhà |
| `POST` | `/api/buildings/{id}/staff` | `ADMIN` | Phân công nhân sự tòa nhà |
| `GET` | `/api/buildings/{id}/staff` | `ADMIN`, `MANAGER`, `ACCOUNTANT` | Danh sách nhân sự tòa nhà |
| `GET` | `/api/buildings/{buildingId}/apartments` | `ADMIN`, `MANAGER`, `ACCOUNTANT` | Danh sách căn hộ trong tòa nhà (lọc `apartmentCode`, `floorNumber`, `status`) |
| `POST` | `/api/buildings/{buildingId}/apartments` | `ADMIN`, `MANAGER` | Tạo căn hộ |
| `GET` | `/api/apartments/{id}` | `ADMIN`, `MANAGER`, `ACCOUNTANT`, `RESIDENT` | Chi tiết căn hộ (kiểm tra quyền căn hộ) |
| `PUT` | `/api/apartments/{id}` | `ADMIN`, `MANAGER` | Cập nhật căn hộ |
| `PATCH` | `/api/apartments/{id}/status` | `ADMIN`, `MANAGER` | Đổi trạng thái căn hộ (chặn chuyển `VACANT`/`MAINTENANCE`/`INACTIVE` khi còn cư dân `ACTIVE`) |

### 2.4. Residents, Ownerships, Residencies & Contracts
| Method | Endpoint | Roles | Mô tả |
|---|---|---|---|
| `GET` | `/api/residents` | `ADMIN`, `MANAGER`, `ACCOUNTANT` | Tìm kiếm cư dân (`keyword`, `status`, `linkedToUser`) |
| `POST` | `/api/residents` | `ADMIN`, `MANAGER` | Tạo hồ sơ cư dân (`userId` tùy chọn) |
| `GET` | `/api/residents/{id}` | `ADMIN`, `MANAGER`, `ACCOUNTANT`, `RESIDENT` | Xem hồ sơ cư dân (`RESIDENT` chỉ xem của mình) |
| `PUT` | `/api/residents/{id}` | `ADMIN`, `MANAGER` | Cập nhật hồ sơ cư dân |
| `PUT` | `/api/residents/{id}/user` | `ADMIN`, `MANAGER` | Liên kết / hủy liên kết tài khoản đăng nhập (1-1) |
| `GET` | `/api/residents/{id}/ownerships` | `ADMIN`, `MANAGER`, `ACCOUNTANT`, `RESIDENT` | Lịch sử sở hữu của cư dân |
| `GET` | `/api/residents/{id}/residencies` | `ADMIN`, `MANAGER`, `ACCOUNTANT`, `RESIDENT` | Lịch sử cư trú của cư dân |
| `GET` | `/api/apartments/{apartmentId}/ownerships` | `ADMIN`, `MANAGER`, `ACCOUNTANT`, `RESIDENT` | Lịch sử sở hữu căn hộ (`activeOnly`) |
| `POST` | `/api/apartments/{apartmentId}/ownerships` | `ADMIN`, `MANAGER` | Ghi nhận chủ sở hữu / đồng sở hữu (tổng tỷ lệ chồng lấn ≤ 100%) |
| `PUT` | `/api/apartments/{apartmentId}/ownerships/{ownershipId}` | `ADMIN`, `MANAGER` | Cập nhật tỷ lệ / ngày kết thúc sở hữu (không xóa lịch sử) |
| `GET` | `/api/apartments/{apartmentId}/residents` | `ADMIN`, `MANAGER`, `ACCOUNTANT`, `RESIDENT` | Lịch sử cư trú căn hộ (`status`, `relationType`: `OWNER`/`TENANT`/`FAMILY_MEMBER`) |
| `POST` | `/api/apartments/{apartmentId}/residents` | `ADMIN`, `MANAGER` | Ghi nhận cư dân sinh sống / thành viên gia đình |
| `PUT` | `/api/apartments/{apartmentId}/residents/{apartmentResidentId}` | `ADMIN`, `MANAGER` | Cập nhật thông tin cư trú |
| `PATCH` | `/api/apartments/{apartmentId}/residents/{apartmentResidentId}/move-out` | `ADMIN`, `MANAGER` | Ghi nhận chuyển đi (`MOVED_OUT`) |
| `GET` | `/api/contracts` | `ADMIN`, `MANAGER`, `ACCOUNTANT`, `RESIDENT` | Danh sách hợp đồng thuê (`apartmentId`, `status`, `residentId`) |
| `POST` | `/api/contracts` | `ADMIN`, `MANAGER` | Tạo hợp đồng thuê (`DRAFT`/`ACTIVE`, chặn trùng hợp đồng `ACTIVE`) |
| `GET` | `/api/contracts/{id}` | `ADMIN`, `MANAGER`, `ACCOUNTANT`, `RESIDENT` | Chi tiết hợp đồng |
| `PUT` | `/api/contracts/{id}` | `ADMIN`, `MANAGER` | Cập nhật hợp đồng / thanh lý (`EXPIRED`/`TERMINATED`) |

### 2.5. Fee Types, Invoices & Debt
| Method | Endpoint | Roles | Mô tả |
|---|---|---|---|
| `GET` | `/api/fee-types` | `ADMIN`, `MANAGER`, `ACCOUNTANT`, `RESIDENT` | Danh sách loại phí (`buildingId`, `includeGlobal`, `calculationMethod`, `isActive`, `effectiveDate`) |
| `POST` | `/api/fee-types` | `ADMIN`, `MANAGER`, `ACCOUNTANT` | Tạo loại phí (global yêu cầu `ADMIN`) |
| `PUT` | `/api/fee-types/{id}` | `ADMIN`, `MANAGER`, `ACCOUNTANT` | Cập nhật loại phí |
| `GET` | `/api/invoices` | `ADMIN`, `MANAGER`, `ACCOUNTANT`, `RESIDENT` | Danh sách hóa đơn (`apartmentId`, `billingPeriod`, `status`) |
| `POST` | `/api/invoices` | `ADMIN`, `MANAGER`, `ACCOUNTANT` | Tạo hóa đơn theo kỳ (backend tự tính `BigDecimal` + lưu snapshot) |
| `GET` | `/api/invoices/{id}` | `ADMIN`, `MANAGER`, `ACCOUNTANT`, `RESIDENT` | Chi tiết hóa đơn kèm `details` |
| `POST` | `/api/invoices/{id}/details` | `ADMIN`, `MANAGER`, `ACCOUNTANT` | Thêm chi tiết hóa đơn (hỗ trợ `previousReading`/`currentReading`) |
| `PATCH` | `/api/invoices/{id}/cancel` | `ADMIN`, `MANAGER`, `ACCOUNTANT` | Hủy hóa đơn `ISSUED` chưa có thanh toán |
| `GET` | `/api/apartments/{apartmentId}/invoices` | `ADMIN`, `MANAGER`, `ACCOUNTANT`, `RESIDENT` | Danh sách hóa đơn theo căn hộ |
| `GET` | `/api/apartments/{apartmentId}/debt` | `ADMIN`, `MANAGER`, `ACCOUNTANT`, `RESIDENT` | Tổng hợp công nợ căn hộ từ hóa đơn & thanh toán đã xác nhận |

### 2.6. Online Payments (Sandbox)
| Method | Endpoint | Roles | Mô tả |
|---|---|---|---|
| `POST` | `/api/payments` | `ADMIN`, `MANAGER`, `ACCOUNTANT`, `RESIDENT` | Tạo đơn thanh toán (hỗ trợ thanh toán một phần, `idempotencyKey`) và URL sandbox |
| `GET` | `/api/payments/{id}` | `ADMIN`, `MANAGER`, `ACCOUNTANT`, `RESIDENT` | Chi tiết đơn thanh toán và các giao dịch |
| `GET` | `/api/invoices/{invoiceId}/payments` | `ADMIN`, `MANAGER`, `ACCOUNTANT`, `RESIDENT` | Lịch sử thanh toán theo hóa đơn |
| `POST` | `/api/payments/webhook/{provider}` | Public (HMAC Verified) | Webhook/IPN (`vnpay`, `vietqr`) — idempotent, cập nhật nguyên tử 4 bảng |
| `GET` | `/api/payments/return/{provider}` | Public (Read-Only) | Trang trả về trình duyệt — chỉ đọc trạng thái, không tự xác nhận thanh toán |
