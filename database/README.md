# Quy chuẩn Cơ sở dữ liệu — Dự án BlueMoon

Tài liệu này quy định các tiêu chuẩn kỹ thuật, quy ước đặt tên và quy trình làm việc với cơ sở dữ liệu cho dự án **BlueMoon** (Website quản lý chung cư).

---

## 1. Công nghệ sử dụng

| Thành phần | Công nghệ / Phiên bản | Vai trò |
|---|---|---|
| Hệ quản trị CSDL | **PostgreSQL 18** | Lưu trữ dữ liệu quan hệ, ràng buộc toàn vẹn và truy vấn |
| Ngôn ngữ Backend | **Java 21** | Nền tảng phát triển backend (sử dụng `java.time.*`, `BigDecimal`) |
| Framework | **Spring Boot 3.x** | Khung ứng dụng backend và cấu hình datasource/HikariCP |
| Tầng truy cập dữ liệu | **Spring Data JPA / Hibernate** | ORM ánh xạ Entity với bảng PostgreSQL |
| Quản lý Schema Migration | **Flyway** | Quản lý phiên bản schema theo tuần tự (`versioned SQL`) |

### Cấu trúc thư mục liên quan

```text
bluemoon/
├── backend/
│   └── src/
│       └── main/
│           └── resources/
│               └── db/
│                   └── migration/   # Các file Flyway migration chính thức (V*__*.sql, R__*.sql)
├── database/
│   ├── README.md                    # Quy chuẩn DB (tài liệu này)
│   ├── diagrams/                    # Sơ đồ ERD (DBML, Mermaid, Draw.io, PNG/SVG)
│   ├── scripts/                     # Script tiện ích vận hành (init local DB, backup, restore)
│   └── seeds/                       # Dữ liệu mẫu phục vụ môi trường dev/test (không chạy ở prod)
└── docs/
    └── DATABASE_DESIGN.md           # Tài liệu thiết kế kiến trúc cơ sở dữ liệu
```

> **Lưu ý về Flyway và `.gitkeep`:** Các thư mục trống hiện có tệp `.gitkeep` để Git quản lý được cấu trúc thư mục. Flyway mặc định chỉ quét các tệp có đuôi `.sql` tuân theo quy ước tiền tố (`V`, `R`), nên `.gitkeep` không ảnh hưởng đến quá trình migration.

### Quy chuẩn tích hợp PostgreSQL 18 + Hibernate + Flyway

- Bảng mã cơ sở dữ liệu bắt buộc là `UTF8`.
- Múi giờ lưu trữ mặc định của session/database là `UTC` (`SET TIME ZONE 'UTC'`).
- Trên Spring Boot 3.x, Flyway chịu trách nhiệm tạo và nâng cấp schema; Hibernate phải cấu hình:
  - `spring.jpa.hibernate.ddl-auto=validate`
  - `spring.flyway.enabled=true`
- **Tuyệt đối không** dùng `ddl-auto=update` hoặc `create-drop` ở môi trường staging/production.
- Các kiểu `ENUM` nghiệp vụ lưu dưới dạng `VARCHAR` + `CHECK` constraint ở PostgreSQL và ánh xạ `@Enumerated(EnumType.STRING)` trong JPA để tránh sự cố mở rộng/rollback khi dùng PostgreSQL native `CREATE TYPE ... AS ENUM`.

---

## 2. Quy tắc đặt tên bảng và cột

### 2.1. Quy tắc chung
- Sử dụng **`snake_case`**, viết **chữ thường hoàn toàn** (`lowercase`), chỉ dùng ký tự ASCII (`a-z`, `0-9`, `_`).
- Không dùng tiếng Việt có dấu, không viết tắt khó hiểu, không chứa khoảng trắng hoặc dấu gạch ngang (`-`).
- Tránh dùng từ khóa dự trữ của SQL/PostgreSQL làm tên bảng hoặc tên cột (ví dụ: `user`, `order`, `group`, `check`, `table`, `type`, `status` cần cân nhắc ngữ cảnh — với bảng người dùng bắt buộc đặt `users` hoặc `app_users`, với loại phí đặt `fee_types`).

### 2.2. Đặt tên bảng (Tables)
- Sử dụng **danh từ số nhiều** (`plural`):
  - Đúng: `apartments`, `households`, `residents`, `vehicles`, `fee_types`, `invoices`, `invoice_items`, `payments`, `users`, `roles`, `audit_logs`.
  - Sai: `apartment`, `tbl_resident`, `Apartment`, `HoaDon`.
- Bảng liên kết nhiều-nhiều (junction/association table) ghép tên hai thực thể theo ngữ nghĩa:
  - Ví dụ: `household_residents`, `user_roles`.

### 2.3. Đặt tên cột (Columns)
- Sử dụng **danh từ hoặc cụm danh từ số ít** (`singular`), `snake_case`:
  - Ví dụ: `full_name`, `apartment_code`, `floor_number`, `area_sqm`, `license_plate`.
- **Cột Boolean**: bắt đầu bằng tiền tố `is_` hoặc `has_` (không dùng phủ định kép như `is_not_active`):
  - Ví dụ: `is_active`, `is_head`, `is_mandatory`, `has_parking_slot`.
- **Cột Thời gian / Ngày tháng**:
  - Thời điểm có giờ (`TIMESTAMPTZ`): hậu tố `_at` (ví dụ: `created_at`, `updated_at`, `deleted_at`, `paid_at`, `verified_at`).
  - Ngày lịch (`DATE`): hậu tố `_date` hoặc tiền tố ngữ nghĩa rõ ràng (ví dụ: `birth_date`, `move_in_date`, `move_out_date`, `due_date`, `billing_period`).
- **Cột Tiền tệ**: sử dụng hậu tố `_amount`, `_fee`, `_price`, `_balance`:
  - Ví dụ: `unit_price`, `total_amount`, `paid_amount`, `remaining_balance`.
- **Cột Trạng thái / Phân loại**: dùng `status`, `residence_status`, `payment_method`, `vehicle_type`.

### 2.4. Đặt tên ràng buộc và chỉ mục (Constraints & Indexes)
Áp dụng quy ước đặt tên tường minh để dễ đọc log lỗi PostgreSQL và kiểm soát migration:

| Loại đối tượng | Quy ước đặt tên | Ví dụ |
|---|---|---|
| Primary Key | `pk_<table_name>` | `pk_apartments` |
| Foreign Key | `fk_<table_name>__<referenced_table>` (hoặc `__<col>` nếu nhiều FK cùng bảng) | `fk_invoices__apartments`, `fk_payments__confirmed_by_user` |
| Unique Constraint | `uq_<table_name>__<col1>_<col2>` | `uq_apartments__apartment_code` |
| Check Constraint | `ck_<table_name>__<rule_name>` | `ck_invoices__total_amount_non_negative` |
| Index thường | `idx_<table_name>__<col1>_<col2>` | `idx_invoices__apartment_id_status` |
| Partial Unique Index | `uidx_<table_name>__<rule_name>` | `uidx_households__active_per_apartment` |

---

## 3. Quy tắc Primary Key và Foreign Key

### 3.1. Primary Key (PK)
- Các bảng sử dụng khóa chính surrogate kiểu `BIGINT GENERATED BY DEFAULT AS IDENTITY` (tương ứng `Long` với `GenerationType.IDENTITY` trong JPA):
  - Đặt tên khóa chính theo quy ước `<singular_table>_id` (ví dụ: `user_id`, `role_id`, `apartment_id`) hoặc `id` thống nhất theo từng miền đã đặc tả trong `docs/DATA_DICTIONARY.md`.
  - Bảng nối nhiều-nhiều thuần túy không cần khóa thay thế riêng (như `user_roles`) dùng Composite Primary Key `(user_id, role_id)`.
  - Nếu một thực thể cần mã định danh công khai không đoán được qua API (ví dụ link thanh toán hoặc QR hóa đơn), bổ sung thêm cột `public_id UUID NOT NULL DEFAULT uuidv7()` (tận dụng hàm `uuidv7()` chuẩn của **PostgreSQL 18** cho UUID có thứ tự thời gian, tránh phân mảnh index) kết hợp `UNIQUE` constraint, vẫn giữ khóa `BIGINT` làm PK nội bộ.
- Các mã nghiệp vụ hiển thị cho người dùng (như `apartment_code`, `invoice_number`, `citizen_id`, `email`) phải đặt làm cột riêng với ràng buộc `UNIQUE`, **không** dùng làm Primary Key.

### 3.2. Foreign Key (FK)
- Tên cột FK đặt theo mẫu `<singular_referenced_table>_id` (ví dụ: `apartment_id`, `household_id`, `resident_id`, `fee_type_id`). Nếu một bảng tham chiếu cùng 1 bảng nhiều lần theo vai trò khác nhau, đặt tên rõ vai trò: `created_by_user_id`, `confirmed_by_user_id`.
- Kiểu dữ liệu cột FK phải trùng khớp tuyệt đối với PK của bảng cha (`BIGINT`).
- **Bắt buộc** khai báo ràng buộc `FOREIGN KEY` ở mức PostgreSQL (không chỉ ánh xạ ở JPA).
- **Bắt buộc tạo Index trên cột FK**: PostgreSQL không tự động đánh index cho cột FK; mỗi cột FK cần có `idx_<table>__<fk_col>` (trừ khi cột đó đã đứng đầu một composite index phù hợp).
- **Quy tắc hành vi tham chiếu (`ON DELETE` / `ON UPDATE`):**
  - Mặc định dùng **`ON DELETE RESTRICT`** cho toàn bộ thực thể nghiệp vụ và tài chính (`apartments`, `households`, `residents`, `invoices`, `payments`) để ngăn chặn mất dữ liệu dây chuyền.
  - Chỉ dùng **`ON DELETE CASCADE`** cho bảng chi tiết phụ thuộc hoàn toàn vòng đời bảng cha và không mang tính kiểm toán độc lập (ví dụ: `user_roles`, hoặc `invoice_items` chỉ khi hóa đơn ở trạng thái nháp được phép xóa theo quy trình kiểm soát chặt).
  - Không xóa vật lý dữ liệu tài chính/cư dân lịch sử; sử dụng trạng thái (`CANCELLED`, `MOVED_OUT`, `INACTIVE`) hoặc soft delete (`deleted_at`).

---

## 4. Quy tắc tạo Migration (Flyway)

### 4.1. Thư mục và quy tắc đặt tên file
Tất cả file migration chính thức đặt tại:
`backend/src/main/resources/db/migration/`

- **Versioned Migration** (chạy 1 lần theo thứ tự):
  - Mẫu: `V<version>__<short_description>.sql` (lưu ý **hai** dấu gạch dưới `__`).
  - `<version>`: Số nguyên tăng dần `1`, `2`, `3`... hoặc `1.0`, `1.1` (khuyến nghị số nguyên tuần tự `V1`, `V2`, `V3`... cho dễ kiểm soát).
  - `<short_description>`: `snake_case`, mô tả ngắn gọn nội dung thay đổi.
  - Ví dụ minh họa định dạng:
    - `V1__create_users_and_roles.sql`
    - `V2__init_property_and_residents.sql`
    - `V3__init_billing_and_vehicles.sql`
- **Repeatable Migration** (chạy lại mỗi khi checksum thay đổi — chỉ dùng cho `VIEW`, `FUNCTION` idempotent):
  - Mẫu: `R__<short_description>.sql` (ví dụ: `R__apartment_debt_summary_view.sql`).

### 4.2. Nguyên tắc bắt buộc khi viết Migration
1. **Không trùng lặp & Không sửa lịch sử:**
   - Luôn kiểm tra các file hiện có trong `backend/src/main/resources/db/migration/` trước khi tạo version mới để tránh trùng số version hoặc trùng lặp DDL.
   - Tuyệt đối **không chỉnh sửa** nội dung file `V*__*.sql` đã commit/merge lên nhánh chung hoặc đã chạy trên DB chia sẻ (sẽ gây lỗi Flyway checksum validation). Muốn sửa cấu trúc, phải tạo migration mới (`V<next>__...`).
2. **Tách biệt Schema và Seed Data:**
   - Không đưa dữ liệu giả lập (test residents, fake invoices) vào thư mục Flyway migration. Dữ liệu test/dev đặt tại `database/seeds/`.
   - Chỉ dữ liệu danh mục hệ thống bất biến tối thiểu (như các `roles` mặc định `ADMIN`, `MANAGER`, `ACCOUNTANT`, `RESIDENT`) mới được cân nhắc đưa vào migration bằng câu lệnh idempotent (`ON CONFLICT DO NOTHING`).
3. **Tính an toàn và nguyên tử:**
   - Mỗi file migration giải quyết một phạm vi logic rõ ràng, tránh gộp quá nhiều thay đổi không liên quan.
   - Hạn chế lệnh làm lock bảng dài trên môi trường có dữ liệu lớn; lưu ý `CREATE INDEX CONCURRENTLY` không chạy được trong transaction block mặc định của Flyway.
   - Mọi migration mới phải được kiểm thử chạy sạch trên DB trống lẫn nâng cấp từ version trước đó (`flyway migrate` + `Spring Boot startup` với `ddl-auto=validate`).

---

## 5. Quy tắc lưu ngày tháng và tiền tệ

### 5.1. Ngày tháng và Thời gian (Date & Time)

| Mục đích | Kiểu PostgreSQL | Kiểu Java 21 / JPA | Quy tắc bắt buộc |
|---|---|---|---|
| Dấu thời gian chính xác (audit, giao dịch, xác nhận) | `TIMESTAMPTZ` (`TIMESTAMP WITH TIME ZONE`) | `java.time.Instant` (hoặc `OffsetDateTime`) | Luôn lưu theo **UTC**. Không dùng `TIMESTAMP` (without time zone) để tránh sai lệch khi server/client đổi múi giờ (`Asia/Ho_Chi_Minh`). |
| Ngày lịch thuần túy (ngày sinh, ngày dọn vào/ra, hạn thanh toán) | `DATE` | `java.time.LocalDate` | Không lưu kèm giờ. |
| Kỳ thu phí hàng tháng | `DATE` (ngày đầu tháng) hoặc `(billing_year SMALLINT, billing_month SMALLINT)` | `LocalDate` hoặc `Short/Integer` | Nếu dùng `DATE` (ví dụ `2026-12-01`), bắt buộc có constraint `EXTRACT(DAY FROM billing_period) = 1`. Nếu dùng 2 cột, bắt buộc có `CHECK (billing_month BETWEEN 1 AND 12)`. |

### 5.2. Tiền tệ (Currency & Monetary Values)

- **Kiểu dữ liệu bắt buộc:** **`NUMERIC(15, 2)`** (hoặc `NUMERIC(18, 2)` cho bảng tổng hợp tài chính cấp hệ thống), ánh xạ sang **`java.math.BigDecimal`** trong Java / Hibernate.
- **Tuyệt đối không** dùng `REAL`, `FLOAT`, `DOUBLE PRECISION` (hoặc `float`/`double` trong Java) để lưu tiền tệ vì sai số làm tròn nhị phân.
- **Đơn vị tiền tệ:**
  - Hệ thống BlueMoon mặc định sử dụng **VND** (`CHAR(3) NOT NULL DEFAULT 'VND'`).
  - Các bảng giao dịch tài chính (`fee_types`, `invoices`, `invoice_items`, `payments`) cần kiểm soát đơn vị tiền tệ nhất quán và có `CHECK` constraint kiểm tra giá trị hợp lệ (ví dụ: `total_amount >= 0`, `paid_amount > 0`, `unit_price >= 0`).
- **Quy tắc Snapshot & Làm tròn:**
  - Khi xuất hóa đơn (`invoices` / `invoice_items`), phải **sao chép (snapshot)** đơn giá (`unit_price`) và cách tính tại thời điểm lập vào `invoice_items`. Không tính động bằng cách join ngược lại bảng giá hiện hành, để đảm bảo lịch sử hóa đơn cũ không bị thay đổi khi Ban quản lý điều chỉnh biểu phí mới.
  - Phép tính trong tầng Java sử dụng `BigDecimal` với `RoundingMode.HALF_UP` (với VND làm tròn chuẩn theo quy chế Ban quản lý trước khi lưu).
