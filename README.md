# BlueMoon – Hệ thống Quản lý Chung cư

Hệ thống quản lý chung cư toàn diện cho **Ban quản lý tòa nhà**, **Kế toán** và **Cư dân**, bao gồm quản lý tòa nhà/căn hộ, hồ sơ cư dân, đồng sở hữu, hợp đồng thuê, biểu phí, phát hành hóa đơn, theo dõi công nợ và thanh toán trực tuyến (Sandbox VNPAY).

---

## 1. Mục tiêu dự án

- **Số hóa và tập trung hóa công tác quản lý chung cư:** Quản lý thống nhất thông tin tòa nhà, căn hộ, hồ sơ cư dân, lịch sử sở hữu, hợp đồng thuê, biểu phí, hóa đơn và công nợ trên một nền tảng duy nhất.
- **Phân quyền chặt chẽ theo vai trò và phạm vi:** Tách biệt rõ quyền hạn giữa Quản trị viên (`ADMIN`), Quản lý tòa nhà (`MANAGER`), Kế toán (`ACCOUNTANT`) và Cư dân (`RESIDENT`), giới hạn dữ liệu theo tòa nhà được phân công và căn hộ được liên kết.
- **Minh bạch và nhất quán về tài chính:** Mọi phép tính phí, tổng tiền hóa đơn, công nợ và trạng thái thanh toán đều do Backend và PostgreSQL kiểm soát; hỗ trợ thanh toán trực tuyến qua cổng Sandbox có xác minh chữ ký và cơ chế webhook chống xử lý trùng lặp.
- **Tối ưu trải nghiệm sử dụng:** Tách biệt rõ nghiệp vụ quản trị tổng quan tòa nhà và quản lý chi tiết căn hộ, đồng thời cung cấp cổng thông tin giúp cư dân chủ động tra cứu căn hộ, hóa đơn và lịch sử thanh toán.

---

## 2. Danh sách các tính năng chính

### Xác thực & Phân quyền người dùng
- Đăng nhập, đăng xuất bằng JWT (HMAC-SHA256), xem thông tin tài khoản và tự động bảo vệ route theo vai trò.
- Quản lý tài khoản người dùng (dành cho `ADMIN`): tạo tài khoản nhân sự/cư dân, gán vai trò, phân công nhân sự quản lý theo từng tòa nhà và quản lý trạng thái tài khoản (`ACTIVE` / `LOCKED`).

### Quản lý Tòa nhà (Building Management)
- Xem danh sách tòa nhà có phân trang, tìm kiếm theo mã tòa nhà, tên tòa nhà, địa chỉ và lọc theo trạng thái.
- Thêm mới, chỉnh sửa thông tin tòa nhà.
- Xem chi tiết tòa nhà kèm thẻ thống kê thời gian thực từ database (tổng số căn hộ, căn hộ có người ở, căn hộ trống, tỷ lệ lấp đầy), danh sách nhân sự phụ trách và nút chuyển nhanh sang danh sách căn hộ thuộc tòa nhà đó.

### Quản lý Căn hộ (Apartment Management)
- Quản lý danh sách căn hộ chi tiết với tìm kiếm theo mã căn hộ, lọc theo tòa nhà, tầng và trạng thái.
- Thêm mới, cập nhật thông tin căn hộ (mã căn hộ, tòa nhà, tầng, diện tích, số phòng ngủ, trạng thái).
- Xem chi tiết căn hộ bao gồm số lượng cư dân hiện tại, thông tin chủ sở hữu, hợp đồng thuê và lịch sử cư trú.

### Quản lý Cư dân, Sở hữu & Hợp đồng thuê
- Quản lý hồ sơ cư dân và liên kết tài khoản đăng nhập với hồ sơ cư dân tương ứng.
- Quản lý tách biệt giữa **quyền sở hữu** (chủ sở hữu / đồng sở hữu), **hợp đồng thuê** và **tình trạng cư trú** thực tế của từng căn hộ.

### Quản lý Biểu phí, Hóa đơn & Công nợ
- Quản lý danh mục loại phí (xem danh sách, thêm mới, cập nhật).
- Tạo và phát hành hóa đơn theo kỳ (có bước xác nhận trước khi phát hành), xem chi tiết từng khoản phí trong hóa đơn.
- Tìm kiếm, phân trang, lọc hóa đơn theo kỳ và theo trạng thái (`UNPAID`, `PARTIAL`, `PAID`, `CANCELLED`).
- Theo dõi công nợ và danh sách hóa đơn quá hạn với số tiền định dạng chuẩn VND lấy trực tiếp từ Backend.

### Thanh toán trực tuyến (Sandbox) & Lịch sử giao dịch
- Cư dân xem danh sách hóa đơn thuộc quyền truy cập, chi tiết khoản phải thu và tạo yêu cầu thanh toán (hỗ trợ thanh toán toàn phần hoặc một phần theo cấu hình Backend, không cho phép tự sửa số tiền phía Frontend).
- Chuyển hướng sang cổng thanh toán Sandbox (VNPAY Sandbox / Mock VietQR) và xác minh trạng thái thanh toán từ Backend sau khi quay lại.
- Xem lịch sử giao dịch thanh toán của từng hóa đơn và thông báo kết quả thành công/thất bại rõ ràng.

### Dashboard tổng quan theo vai trò
- **Admin / Quản lý / Kế toán:** Thống kê tổng quan số tòa nhà, căn hộ, tỷ lệ lấp đầy, hóa đơn và tình hình công nợ.
- **Cư dân:** Hiển thị nhanh căn hộ đang liên kết, các hóa đơn cần thanh toán và điều hướng trực tiếp tới chi tiết căn hộ/hóa đơn.

---

## 3. Kiến trúc & Công nghệ

| Tầng | Công nghệ |
|---|---|
| **Database** | PostgreSQL 18 (UTF-8), Flyway Migrations (`V1`–`V6`), Triggers & Constraints |
| **Backend** | Java 21, Spring Boot 3.4.5, Spring Security, JWT (HMAC-SHA256), Spring Data JPA / Hibernate 6 |
| **Frontend** | React 19, TypeScript (strict), Vite 6, React Router v7, Axios, Tailwind CSS v4, React Hook Form + Zod |
| **Payment Sandbox** | `VnpaySandboxPaymentProvider` (HMAC-SHA512 signed URL + idempotent webhook/IPN) & `MockVietQrSandboxProvider` |

### Cấu trúc thư mục

```text
bluemoon/
├── backend/                 # Spring Boot 3.x REST API + Flyway migrations (V1–V6)
├── frontend/                # React + TypeScript + Vite SPA
├── docs/
│   ├── API_DOCUMENTATION.md # Đặc tả REST API đầy đủ
│   ├── BACKEND_SETUP.md     # Hướng dẫn cấu hình & chạy Backend chi tiết
│   ├── FRONTEND_API_MAPPING.md # Ánh xạ từng trang Frontend với API Backend
│   └── postman/             # Postman collection & environment mẫu
├── SYSTEM_TEST_REPORT.md    # Báo cáo kiểm thử tích hợp hệ thống (5 kịch bản E2E)
└── README.md                # Hướng dẫn chạy toàn hệ thống từ đầu
```

---

## 4. Yêu cầu môi trường (Prerequisites)

- **PostgreSQL 18** (hoặc PostgreSQL 16+) đang chạy ở cổng `5432`
- **Java JDK 21+** (đã kiểm thử trên JDK 21 / JDK 25)
- **Node.js 20+** & **npm 10+** (đã kiểm thử trên Node 24)
- **Git**

---

## 5. Hướng dẫn cài đặt và chạy toàn hệ thống từ đầu

### Bước 1: Tạo Database PostgreSQL 18 (`bluemoon`)

Kết nối PostgreSQL bằng `psql` (với `PGCLIENTENCODING=UTF8` trên Windows) và tạo cơ sở dữ liệu UTF-8:

```sql
CREATE DATABASE bluemoon WITH ENCODING 'UTF8';
ALTER DATABASE bluemoon SET client_encoding TO 'UTF8';
```

> Flyway sẽ tự động chạy 6 file migration (`V1`–`V6`) để khởi tạo toàn bộ bảng, chỉ mục, trigger và dữ liệu vai trò (`ADMIN`, `MANAGER`, `ACCOUNTANT`, `RESIDENT`) ngay khi Backend khởi động.

---

### Bước 2: Cấu hình và chạy Backend (`http://localhost:8080`)

1. Tạo file môi trường từ mẫu:
   ```powershell
   Copy-Item backend\.env.example backend\.env
   ```
2. Chỉnh sửa `backend/.env` (file này đã nằm trong `.gitignore`, **không commit lên Git**):
   - `DB_URL=jdbc:postgresql://localhost:5432/bluemoon`
   - `DB_USERNAME=postgres`
   - `DB_PASSWORD=<mật khẩu PostgreSQL của bạn>`
   - `JWT_SECRET=<chuỗi Base64 tối thiểu 256-bit>`
   - `CORS_ALLOWED_ORIGINS=http://localhost:5173`
   - `DEV_SEED_ENABLED=true` (tùy chọn ở môi trường phát triển để tự tạo 3 tài khoản mẫu)
3. Build và chạy Backend (Windows PowerShell):
   ```powershell
   cd backend
   .\mvnw.cmd clean package -DskipTests
   Get-Content .\.env | Where-Object { $_ -match '^\s*[^#].*=' } | ForEach-Object {
       $k, $v = $_ -split '=', 2
       [Environment]::SetEnvironmentVariable($k.Trim(), $v.Trim(), 'Process')
   }
   java -jar .\target\bluemoon-backend-0.1.0-SNAPSHOT.jar
   ```
4. Kiểm tra Backend hoạt động:
   - Health check: `http://localhost:8080/actuator/health` → `{"status":"UP"}`

---

### Bước 3: Cấu hình và chạy Frontend (`http://localhost:5173`)

1. Tạo file môi trường từ mẫu:
   ```powershell
   Copy-Item frontend\.env.example frontend\.env
   ```
   Đảm bảo `VITE_API_BASE_URL=http://localhost:8080`.
2. Cài đặt phụ thuộc và chạy dev server:
   ```powershell
   cd frontend
   npm install
   npm run dev
   ```
3. Mở trình duyệt tại: **`http://localhost:5173`**

---

## 6. Tài khoản mẫu (khi `DEV_SEED_ENABLED=true`)

| Vai trò | Email | Mật khẩu | Trạng thái |
|---|---|---|---|
| **ADMIN** | `admin@bluemoon.vn` | `Admin@123` | `ACTIVE` |
| **RESIDENT** | `resident@bluemoon.vn` | `Resident@123` | `ACTIVE` |
| **RESIDENT (Khóa)** | `locked@bluemoon.vn` | `Locked@123` | `LOCKED` (dùng kiểm thử chặn đăng nhập) |

---

## 7. Kiểm thử & Build Production

### Backend

```powershell
cd backend
# Chạy toàn bộ Unit Test & Integration Test (H2)
.\mvnw.cmd clean test

# Chạy xác thực Schema trực tiếp trên PostgreSQL 18 (cần nạp biến từ .env)
$env:RUN_PG_SCHEMA_TEST = "true"
.\mvnw.cmd test -Dtest=PostgreSqlSchemaValidationTest
```

### Frontend

```powershell
cd frontend
npm run typecheck
npm run build
```

---

## 8. Tài liệu liên quan

- [Báo cáo kiểm thử tích hợp hệ thống (`SYSTEM_TEST_REPORT.md`)](SYSTEM_TEST_REPORT.md)
- [Đặc tả API Backend (`docs/API_DOCUMENTATION.md`)](docs/API_DOCUMENTATION.md)
- [Hướng dẫn thiết lập Backend (`docs/BACKEND_SETUP.md`)](docs/BACKEND_SETUP.md)
- [Hướng dẫn Frontend (`frontend/README_FRONTEND.md`)](frontend/README_FRONTEND.md)
- [Ánh xạ trang Frontend – API Backend (`docs/FRONTEND_API_MAPPING.md`)](docs/FRONTEND_API_MAPPING.md)
- [Postman Collection (`docs/postman/`)](docs/postman/)

---

## 8. 5 Tính năng mở rộng (Extended Modules)

| STT | Tính năng | Migration | Backend Package | Frontend Route |
|---|---|---|---|---|
| 1 | **Quản lý khách đến thăm (Visitor Management)** | `V9__create_visitor_registrations.sql` | `com.bluemoon.visitor` | `/visitors` |
| 2 | **Đặt lịch tiện ích chung (Facility Booking)** | `V10__create_facilities_and_bookings.sql` | `com.bluemoon.facility` | `/facilities` |
| 3 | **Quản lý bưu phẩm (Parcel Management)** | `V11__create_parcels.sql` | `com.bluemoon.parcel` | `/parcels`, `/my-parcels` |
| 4 | **Quản lý phương tiện & gửi xe (Vehicle & Parking)** | `V7__create_vehicle_parking_tables.sql` | `com.bluemoon.parking` | `/parking` |
| 5 | **Quản lý góp ý & khảo sát (Feedback & Surveys)** | `V8__create_feedback_and_surveys_tables.sql` | `com.bluemoon.feedback` | `/feedback-surveys` |
