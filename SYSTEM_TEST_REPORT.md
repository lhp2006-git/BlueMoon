# BlueMoon System Integration Test Report

**Ngày thực hiện:** 2026-12-17  
**Vai trò thực hiện:** Tech Lead – System Integration  
**Mục tiêu:** Đảm bảo Frontend (React + TypeScript + Vite), Backend (Spring Boot 3.4.5 + Spring Security + JWT + Flyway) và Database (PostgreSQL 18.3) hoạt động thống nhất trên dữ liệu thật (không mock API, không giao dịch tiền thật – chỉ dùng VNPAY Sandbox).

---

## 1. Môi trường kiểm thử

| Thành phần | Phiên bản / Cấu hình | Trạng thái |
|---|---|---|
| **Database** | PostgreSQL 18.3 (`bluemoon`, encoding `UTF8`, Flyway `V1`–`V6`) | UP (`Schema version: 6`) |
| **Backend** | Spring Boot 3.4.5, Java 21 release (JDK 25.0.2), Hibernate 6.6.13 | UP (`http://localhost:8080/actuator/health`) |
| **Frontend** | React 19, TypeScript (strict), Vite 6.4.6, Tailwind CSS v4, Axios | UP (`http://localhost:5173`) |
| **Payment Gateway** | `VnpaySandboxPaymentProvider` (HMAC-SHA512, `sandboxMode=true`) | Sandbox only |
| **Flyway Migrations (`V1`–`V6`)** | Kiểm tra `git diff -- backend/src/main/resources/db/migration/` | Nguyên vẹn (0 thay đổi) |

---

## 2. Kiểm tra kết nối & đồng bộ DTO / JSON (FE ↔ BE ↔ DB)

- **Kết nối FE → BE:** `VITE_API_BASE_URL=http://localhost:8080`, CORS cho phép `http://localhost:5173`, `apiClient` đính kèm `Authorization: Bearer <token>` và tự động xử lý `401` (redirect `/session-expired`) / `403`.
- **Kết nối BE → PostgreSQL 18:** Flyway xác thực 6 migration (`V1`–`V6`), Hibernate `ddl-auto=validate` khớp 100% toàn bộ 16 repository/entity (`PostgreSqlSchemaValidationTest`: PASS).
- **Đồng bộ tên trường JSON:** Đối chiếu toàn bộ 20+ Response/Request DTO của Backend với `frontend/src/types/domain.ts` và `frontend/src/services/*.ts` (`CurrentUser`, `Building`, `Apartment`, `Resident`, `ApartmentOwnership`, `ApartmentResident`, `Contract`, `FeeType`, `Invoice`, `InvoiceDetail`, `ApartmentDebt`, `PaymentOrder`, `PaymentTransaction`, `PaymentDetail`, `PaymentInitiationResult`, `AdminUser`) — **100% khớp tên trường và kiểu dữ liệu**.

---

## 3. Kết quả kiểm thử 5 Kịch bản tích hợp E2E (Backend + PostgreSQL 18 thật)

**Tổng kết E2E:** **34/34 PASS (0 FAIL)**

### KỊCH BẢN 1 – ADMIN (6/6 PASS)

| Mã | Kịch bản kiểm thử | Kết quả | Minh chứng thực tế |
|---|---|---|---|
| `1.1` | Đăng nhập tài khoản ADMIN (`admin@bluemoon.vn`) | **PASS** | `HTTP 200`, `roles=ADMIN`, nhận JWT hợp lệ |
| `1.2` | Xem Dashboard (tòa nhà, cư dân, hóa đơn, tài khoản) | **PASS** | `GET /api/auth/me`, `/api/buildings`, `/api/residents`, `/api/invoices`, `/api/admin/users` đều `HTTP 200` |
| `1.3` | Tạo 2 tòa nhà (`E2EA`, `E2EB`) | **PASS** | `POST /api/buildings` → `HTTP 201` (`buildingAId=8`, `buildingBId=9`) |
| `1.4` | Tạo căn hộ (`A101`, `B201`) cho 2 tòa nhà | **PASS** | `POST /api/buildings/{id}/apartments` → `HTTP 201` (`aptAId=5`, `aptBId=6`) |
| `1.5` | Tạo tài khoản nhân viên mới | **PASS** | `POST /api/admin/users` → `HTTP 201` (`staffUserId=8`) |
| `1.6` | Phân quyền `MANAGER` toàn cục + gán phạm vi chỉ Tòa A | **PASS** | `POST /api/admin/users/{id}/roles` & `/building-roles` → `HTTP 200` |

### KỊCH BẢN 2 – BAN QUẢN LÝ (8/8 PASS)

| Mã | Kịch bản kiểm thử | Kết quả | Minh chứng thực tế |
|---|---|---|---|
| `2.1` | Đăng nhập tài khoản Manager vừa tạo | **PASS** | `HTTP 200`, `buildingRoles=1` |
| `2.2` | Xem danh sách tòa nhà được phân công | **PASS** | `GET /api/buildings` chỉ trả về đúng 1 tòa nhà (`buildingId=8`, không thấy Tòa B) |
| `2.3` | Cập nhật căn hộ `A101` (`80 m²`) và trạng thái `OCCUPIED` | **PASS** | `PUT /api/apartments/5` & `PATCH .../status` → `HTTP 200`, `areaM2=80`, `status=OCCUPIED` |
| `2.4` | Tạo 3 cư dân: Chủ sở hữu (không login), Người thuê (liên kết user), Thành viên gia đình (không login) | **PASS** | `POST /api/residents` → `HTTP 201` (`ownerId=6`, `tenantId=7`, `familyId=8`) |
| `2.5` | Ghi nhận đồng sở hữu căn hộ `A101` (60% + 40% = 100%) | **PASS** | `POST /api/apartments/5/ownerships` → `HTTP 201` (`own1Id=7`, `own2Id=8`) |
| `2.6` | Tạo hợp đồng thuê trạng thái `ACTIVE` | **PASS** | `POST /api/contracts` → `HTTP 201` (`contractId=3`, `status=ACTIVE`) |
| `2.7` | Ghi nhận cư trú `TENANT` (gắn hợp đồng) và `FAMILY_MEMBER` | **PASS** | `POST /api/apartments/5/residents` → `HTTP 201` (`tenantResidencyId=4`, `familyResidencyId=5`) |
| `2.8` | Tạo loại phí `PER_AREA` (12,000đ/m²) & phát hành hóa đơn | **PASS** | Backend tự tính `80 * 12,000 = 960,000.00 VND`, lưu snapshot, `status=ISSUED` |

### KỊCH BẢN 3 – CƯ DÂN (6/6 PASS)

| Mã | Kịch bản kiểm thử | Kết quả | Minh chứng thực tế |
|---|---|---|---|
| `3.1` | Đăng nhập tài khoản cư dân liên kết với `A101` | **PASS** | `HTTP 200` |
| `3.2` | Xem thông tin căn hộ `A101` được liên kết | **PASS** | `GET /api/apartments/5` → `HTTP 200`, `code=A101` |
| `3.3` | Xem chi tiết hóa đơn & danh sách hóa đơn căn hộ | **PASS** | `GET /api/invoices/5` & `/api/apartments/5/invoices` → `HTTP 200`, `total=960000.00` |
| `3.4` | Xem công nợ căn hộ | **PASS** | `GET /api/apartments/5/debt` → `HTTP 200`, `remainingDebt=960000.00`, `unpaidCount=1` |
| `3.5` | Tạo yêu cầu thanh toán sandbox VNPAY (một phần 460,000đ) + xác nhận webhook HMAC-SHA512 | **PASS** | `sandboxMode=true`, `paymentUrl` có `vnp_SecureHash`; sau webhook: `orderStatus=SUCCEEDED`, `invStatus=PARTIAL`, `paid=460000.00` |
| `3.6` | Xem lịch sử giao dịch thanh toán của hóa đơn | **PASS** | `GET /api/invoices/5/payments` → `HTTP 200`, `historyCount=1` |

### KỊCH BẢN 4 – KIỂM THỬ BẢO MẬT (7/7 PASS)

| Mã | Kịch bản kiểm thử | Kết quả | Minh chứng thực tế |
|---|---|---|---|
| `4.1` | Người chưa đăng nhập truy cập API bảo vệ (`GET /api/buildings`) | **PASS** | `HTTP 401 Unauthorized` |
| `4.2` | Cư dân truy cập dữ liệu căn hộ khác (`B201`) | **PASS** | `HTTP 403 Forbidden` |
| `4.3` | Nhân viên truy cập tòa nhà không được phân công (`Tòa B` & `B201`) | **PASS** | `HTTP 403 Forbidden` cho cả 2 endpoint |
| `4.4` | Người dùng thường (`RESIDENT`) gọi API quản trị (`/api/admin/users`) | **PASS** | `HTTP 403 Forbidden` |
| `4.5` | Gửi JWT token sai định dạng / không hợp lệ | **PASS** | `HTTP 401 Unauthorized` |
| `4.6` | Gửi JWT token đã hết hạn (`exp` trong quá khứ) | **PASS** | `HTTP 401 Unauthorized` |
| `4.7` | Đăng nhập tài khoản bị khóa (`locked@bluemoon.vn`) | **PASS** | `HTTP 403 Forbidden` |

### KỊCH BẢN 5 – KIỂM THỬ DỮ LIỆU & ĐỒNG THỜI (7/7 PASS)

| Mã | Kịch bản kiểm thử | Kết quả | Minh chứng thực tế |
|---|---|---|---|
| `5.1` | Tạo dữ liệu trùng (mã tòa nhà trùng, kỳ hóa đơn trùng) | **PASS** | `HTTP 409 Conflict` cho cả 2 trường hợp |
| `5.2` | Gửi dữ liệu thiếu trường bắt buộc (`POST /api/buildings` rỗng) | **PASS** | `HTTP 400`, `code=VALIDATION_ERROR`, `errors=4` |
| `5.3` | Ngày tháng không hợp lệ (`endDate < startDate`, `validTo < validFrom`) | **PASS** | `HTTP 400 Bad Request` cho cả hợp đồng và sở hữu |
| `5.4` | Gửi trùng webhook thanh toán (cùng `vnp_EventId`) | **PASS** | `HTTP 200`, `duplicate=true`, `paidAmount` giữ nguyên `460000.00` (idempotent) |
| `5.5` | Gửi webhook sai chữ ký HMAC-SHA512 | **PASS** | `HTTP 400 Bad Request` |
| `5.6` | Tạo thanh toán vượt số tiền công nợ còn lại (`600,000 > 500,000`) | **PASS** | `HTTP 400 Bad Request` |
| `5.7` | Thao tác đồng thời 2 luồng thêm tỷ lệ sở hữu `60% + 60%` trên cùng căn hộ `B201` | **PASS** | Khóa `FOR UPDATE` tuần tự hóa giao dịch: 1 luồng `201`, 1 luồng `409`, tổng sở hữu = `60%` (≤ 100%) |

---

## 4. Các lỗi tích hợp đã phát hiện, nguyên nhân gốc và cách khắc phục

Tất cả 4 lỗi PostgreSQL dưới đây đều không lộ ra trên H2 in-memory mà chỉ phát hiện khi tích hợp trực tiếp với **PostgreSQL 18.3**, và đã được khắc phục hoàn toàn mà **không sửa bất kỳ migration cũ (`V1`–`V6`) nào**:

| # | Lỗi phát hiện | Nguyên nhân gốc | Cách khắc phục | File đã sửa |
|---|---|---|---|---|
| 1 | `ERROR: null value in column "created_at" ... violates not-null constraint` khi tạo `User`, `Building`, ... trên PostgreSQL 18 | `AuditableEntity` dùng `@CreatedDate`/`@LastModifiedDate` nhưng ứng dụng chưa bật `@EnableJpaAuditing`, khiến `created_at`/`updated_at` là `null` khi insert vào PostgreSQL. | Dùng `@CreationTimestamp(source = SourceType.DB)` và `@UpdateTimestamp(source = SourceType.DB)` của Hibernate 6 để luôn sinh `CURRENT_TIMESTAMP` từ DB. | `backend/src/main/java/com/bluemoon/common/entity/AuditableEntity.java` |
| 2 | `ERROR: new row for relation "invoices" violates check constraint "ck_invoices__updated_at_ge_created_at"` khi tạo hóa đơn | Trigger `trg_invoice_details__sync_total` (trong `V5`) cập nhật `invoices` sau khi chèn `invoice_details`, kích hoạt `fn_set_updated_at()` gán `updated_at = CURRENT_TIMESTAMP` (thời điểm bắt đầu transaction `T0`). Nếu `created_at` sinh bằng `Instant.now()` của Java (`T1 > T0`), `updated_at < created_at` sẽ vi phạm CHECK constraint. | 1) `AuditableEntity` dùng `SourceType.DB` để `created_at` nhận đúng `CURRENT_TIMESTAMP` (`T0`) của PostgreSQL.<br>2) `InvoiceService.createInvoice()` tính trước `totalAmount` rồi lưu `Invoice` một lần trước khi lưu `InvoiceDetail`. | `AuditableEntity.java`, `backend/src/main/java/com/bluemoon/invoice/service/InvoiceService.java` |
| 3 | `ERROR: function lower(bytea) does not exist` khi gọi `GET /api/residents` hoặc `GET /api/buildings/{id}/apartments` không truyền từ khóa tìm kiếm | PostgreSQL JDBC không suy luận được kiểu của tham số `null` trong biểu thức JPQL `LOWER(CONCAT('%', :keyword, '%'))` và mặc định bind sang `bytea`. | Ép kiểu tường minh `CAST(:keyword AS string)` và `CAST(:apartmentCode AS string)` trong JPQL. | `backend/src/main/java/com/bluemoon/resident/repository/ResidentRepository.java`, `backend/src/main/java/com/bluemoon/apartment/repository/ApartmentRepository.java` |
| 4 | `ERROR: could not determine data type of parameter $3` khi gọi `GET /api/invoices` hoặc `GET /api/fee-types` không truyền ngày lọc (`LocalDate = null`) | PostgreSQL 18 yêu cầu biết rõ kiểu dữ liệu của tham số `null` trong điều kiện `(:billingPeriod IS NULL OR ...)` / `(:effectiveDate IS NULL OR ...)`. | Ép kiểu tường minh `CAST(:billingPeriod AS date)` và `CAST(:effectiveDate AS date)` trong JPQL. | `backend/src/main/java/com/bluemoon/invoice/repository/InvoiceRepository.java`, `backend/src/main/java/com/bluemoon/fee/repository/FeeTypeRepository.java` |
| 5 | Giao diện `UsersPage` chưa có form tạo tài khoản nhân viên và gán quyền tòa nhà (mặc dù Backend đã có đầy đủ API) | `userAdminService.ts` mới tích hợp `list`, `lock`, `unlock`; thiếu `create`, `assignRole`, `assignBuildingRole`. | Bổ sung 3 phương thức vào `userAdminService.ts` và thêm modal tạo tài khoản nhân viên + phân quyền hệ thống/tòa nhà trong `UsersPage.tsx`. | `frontend/src/services/userAdminService.ts`, `frontend/src/pages/users/UsersPage.tsx` |

---

## 5. Kết quả Automated Test & Build

| Bộ kiểm thử / Build | Lệnh thực thi | Kết quả |
|---|---|---|
| **Backend Unit & Integration Tests** | `.\mvnw.cmd test` | **97/97 PASS** (0 Failures, 0 Errors) |
| **PostgreSQL 18 Schema Validation** | `RUN_PG_SCHEMA_TEST=true .\mvnw.cmd test -Dtest=PostgreSqlSchemaValidationTest` | **1/1 PASS** (Flyway `V1`–`V6` + Hibernate `validate`) |
| **Live System Integration E2E (5 kịch bản)** | PowerShell E2E Suite trên `http://localhost:8080` + PostgreSQL 18.3 | **34/34 PASS** (0 FAIL) |
| **Frontend TypeScript Strict Check** | `npm run typecheck` | **PASS** (0 lỗi TypeScript) |
| **Frontend Production Build** | `npm run build` | **PASS** (`1754 modules`, 0 cảnh báo chunk, `dist/` hoàn chỉnh) |

**Kết luận:** Hệ thống BlueMoon (Frontend + Backend + PostgreSQL 18) đã tích hợp đồng bộ, vượt qua toàn bộ kiểm thử tự động và 5 kịch bản tích hợp E2E thực tế, sẵn sàng bàn giao và triển khai môi trường thử nghiệm.
