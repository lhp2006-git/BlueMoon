# Hướng dẫn Cài đặt, Chạy Backend & Kiểm thử Postman — BlueMoon

## 1. Yêu cầu môi trường
- **Java:** JDK 21 trở lên (`JAVA_HOME` được cấu hình).
- **Database:** PostgreSQL 18 (có extension `btree_gist`, tự động bật bởi migration `V4`).
- **Build tool:** Maven Wrapper đi kèm (`backend/mvnw.cmd` trên Windows hoặc `backend/mvnw` trên macOS/Linux).
- **API Testing:** Postman (v10+).

---

## 2. Cấu hình Cơ sở dữ liệu & Biến môi trường

1. Tạo database PostgreSQL:
   ```sql
   CREATE DATABASE bluemoon;
   ```
2. Sao chép file biến môi trường mẫu:
   ```powershell
   Copy-Item backend\.env.example backend\.env
   ```
3. Cập nhật các giá trị cục bộ trong `backend/.env` (file `.env` đã nằm trong `.gitignore`, **tuyệt đối không commit lên Git**):
   - `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`
   - `JWT_SECRET` (chuỗi Base64 tối thiểu 256-bit)
   - `CORS_ALLOWED_ORIGINS` (ví dụ `http://localhost:3000,http://localhost:5173`)
   - `VNPAY_TMN_CODE`, `VNPAY_HASH_SECRET` (khóa sandbox dùng để ký HMAC-SHA512)
   - `VIETQR_WEBHOOK_SECRET` (khóa sandbox mock)

---

## 3. Chạy Kiểm thử & Build Backend

Trên Windows PowerShell (từ thư mục `backend/`):

```powershell
# 1. Chạy toàn bộ unit test & integration test
.\mvnw.cmd clean test

# 2. Đóng gói JAR production
.\mvnw.cmd package
```

> **Kiểm tra schema thật với PostgreSQL + Flyway (tùy chọn):**
> ```powershell
> $env:RUN_PG_SCHEMA_TEST="true"
> $env:DB_URL="jdbc:postgresql://localhost:5432/bluemoon"
> $env:DB_USERNAME="postgres"
> $env:DB_PASSWORD="your_password"
> .\mvnw.cmd test -Dtest=PostgreSqlSchemaValidationTest
> ```

---

## 4. Khởi chạy Backend

Nạp biến môi trường (hoặc truyền qua IDE Run Configuration) rồi chạy:

```powershell
cd backend
.\mvnw.cmd spring-boot:run
```

Khi khởi động thành công:
- Flyway tự động chạy migration `V1` → `V6`.
- Hibernate kiểm định toàn bộ 16 entity (`ddl-auto=validate`).
- Health check tại: `GET http://localhost:8080/actuator/health` → `{"status":"UP"}`.

---

## 5. Hướng dẫn Kiểm thử API bằng Postman

1. Mở **Postman** → **Import** 2 tệp trong `docs/postman/`:
   - Collection: `docs/postman/BlueMoon_Backend.postman_collection.json`
   - Environment: `docs/postman/BlueMoon_Local.postman_environment.json`
2. Chọn environment **BlueMoon Local Environment** ở góc phải trên và điền `adminEmail`, `adminPassword`, `vnpaySandboxSecret` khớp với cấu hình local của bạn.
3. Chạy lần lượt theo thứ tự thư mục trong Collection:
   1. **1. Auth → Login**: script test tự động lưu `accessToken` vào environment cho toàn bộ request sau.
   2. **3. Buildings & Apartments**: tạo tòa nhà và căn hộ (tự động lưu `buildingId`, `apartmentId`).
   3. **4. Residents, Ownerships, Residencies & Contracts**: tạo cư dân (có thể không có tài khoản đăng nhập), ghi nhận đồng sở hữu (kiểm tra tổng tỷ lệ ≤ 100%), ghi nhận cư trú (`OWNER`/`TENANT`/`FAMILY_MEMBER`) và hợp đồng thuê.
   4. **5. Fee Types, Invoices & Debt**: tạo loại phí (`FIXED`, `PER_AREA`, `PER_PERSON`, `METERED`), tạo hóa đơn theo kỳ (backend tự tính tiền và lưu snapshot) và kiểm tra `GET /api/apartments/{{apartmentId}}/debt`.
   5. **6. Online Sandbox Payments**:
      - Chạy **Create Payment Order (VNPAY Sandbox)** → nhận URL thanh toán sandbox và tự động lưu `paymentOrderId`, `orderCode`.
      - Chạy **Simulate VNPAY Sandbox Webhook (Auto-Signed HMAC-SHA512)** → pre-request script tự ký HMAC-SHA512 đúng chuẩn VNPAY gửi vào `POST /api/payments/webhook/vnpay`.
      - Gửi lại request webhook lần 2 để xác nhận cơ chế **idempotency** trả về `duplicate: true` và không cộng dồn tiền.
      - Kiểm tra lại `GET /api/invoices/{{invoiceId}}` và `GET /api/apartments/{{apartmentId}}/debt` để xác nhận trạng thái `PARTIAL` / `PAID` và số tiền còn lại.
