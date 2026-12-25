# Kiến trúc Backend — Dự án BlueMoon

Tài liệu này mô tả kiến trúc chuẩn hóa của tầng backend cho website quản lý chung cư **BlueMoon**, xây dựng theo mô hình **Package-by-Feature kết hợp phân lớp (Layered Architecture)**.

---

## 1. Công nghệ Bắt buộc

| Thành phần | Công nghệ / Phiên bản | Vai trò |
|---|---|---|
| Ngôn ngữ | **Java 21** (`maven.compiler.release=21`) | Record, pattern matching, `java.time.Instant`/`LocalDate`, `BigDecimal` |
| Framework | **Spring Boot 3.4.5** (Spring Boot 3.x) | Web REST API, Auto-configuration, Actuator |
| Build Tool | **Maven 3.9.x** (`backend/pom.xml`) | Quản lý phụ thuộc, build, đóng gói JAR và chạy test |
| Persistence | **Spring Data JPA + Hibernate 6** | Ánh xạ Entity/Repository, `ddl-auto=validate`, `open-in-view=false` |
| Database | **PostgreSQL 18** | Lưu trữ quan hệ, ràng buộc toàn vẹn (`V1`–`V6`, 16 bảng) |
| Migration | **Flyway** (`flyway-core` + `flyway-database-postgresql`) | Quản lý phiên bản schema tự động từ `classpath:db/migration` |
| Security | **Spring Security 6 + JWT (`jjwt 0.12.6`)** | Xác thực stateless Bearer JWT, mã hóa mật khẩu BCrypt, `@EnableMethodSecurity` |
| Testing | **JUnit 5 + Mockito + Spring Security Test** | Unit test và context/integration test |

---

## 2. Cấu trúc Thư mục Backend (Package-by-Feature + Layered)

```text
backend/
├── pom.xml
├── .mvn/wrapper/maven-wrapper.properties
├── src/
│   ├── main/
│   │   ├── java/com/bluemoon/
│   │   │   ├── BlueMoonApplication.java        # Điểm khởi chạy Spring Boot
│   │   │   ├── config/                         # Cấu hình ứng dụng (JPA Auditing, Security)
│   │   │   │   ├── JpaAuditingConfig.java
│   │   │   │   └── SecurityConfig.java
│   │   │   ├── common/                         # Thành phần dùng chung toàn hệ thống
│   │   │   │   ├── api/ApiResponse.java
│   │   │   │   ├── entity/AuditableEntity.java
│   │   │   │   └── exception/
│   │   │   │       ├── ErrorCode.java
│   │   │   │       ├── AppException.java
│   │   │   │       └── GlobalExceptionHandler.java
│   │   │   ├── security/                       # Xác thực JWT & Filter stateless
│   │   │   │   ├── JwtProperties.java
│   │   │   │   ├── JwtTokenProvider.java
│   │   │   │   └── JwtAuthenticationFilter.java
│   │   │   ├── auth/                           # Đăng nhập, refresh token, logout
│   │   │   ├── user/                           # users, roles, user_roles
│   │   │   ├── building/                       # buildings, building_user_roles
│   │   │   ├── apartment/                      # apartments, apartment_ownerships, contracts, apartment_residents
│   │   │   ├── resident/                       # residents
│   │   │   ├── fee/                            # fee_types
│   │   │   ├── invoice/                        # invoices, invoice_details
│   │   │   └── payment/                        # payment_orders, payment_transactions, payment_webhook_events
│   │   └── resources/
│   │       ├── application.yml                 # Cấu hình PostgreSQL 18, Hibernate validate, Flyway, JWT
│   │       └── db/migration/                   # Các file Flyway SQL bất biến (V1__ .. V6__)
│   └── test/
│       ├── java/com/bluemoon/
│       │   ├── BlueMoonApplicationTests.java
│       │   └── security/
│       │       ├── JwtTokenProviderTest.java
│       │       └── JwtAuthenticationFilterTest.java
│       └── resources/
│           └── application-test.yml
```

### Quy ước phân lớp bên trong mỗi Feature Package

Mỗi module nghiệp vụ (`auth`, `user`, `building`, `apartment`, `resident`, `fee`, `invoice`, `payment`) tổ chức nội bộ theo đúng 6 sub-package khi triển khai:

1. `controller/` — Tiếp nhận HTTP request, validate đầu vào (`@Valid`), trả về `ApiResponse<T>`. Không chứa logic nghiệp vụ hay truy cập trực tiếp `Repository`.
2. `service/` — Chứa toàn bộ business logic, quản lý `@Transactional`, kiểm tra phân quyền theo tòa nhà (`building_user_roles`) và gọi `Repository`.
3. `repository/` — Kế thừa `JpaRepository`, chỉ xử lý truy vấn dữ liệu (JPQL / native SQL khi cần tối ưu).
4. `entity/` — Ánh xạ JPA 1-1 với bảng PostgreSQL; kế thừa `AuditableEntity` nếu bảng có `created_at`/`updated_at`; **không** trả trực tiếp Entity ra Controller; hạn chế quan hệ hai chiều không cần thiết.
5. `dto/` — Java `record` cho Request/Response tách biệt khỏi Entity để tránh lộ `password_hash` và tránh vòng lặp JSON.
6. `mapper/` — Chuyển đổi sạch giữa `Entity` và `DTO`.

---

## 3. Tích hợp Database, Flyway và Hibernate

- **Flyway là nguồn chân lý duy nhất cho DDL:** Toàn bộ 6 file migration (`V1`–`V6`, 16 bảng) nằm tại `backend/src/main/resources/db/migration/` được giữ nguyên tuyệt đối, không chỉnh sửa lịch sử.
- **Hibernate `ddl-auto: validate`:** Đảm bảo mọi JPA Entity thêm mới phải khớp chính xác kiểu dữ liệu PostgreSQL (`BIGINT`, `NUMERIC`, `DATE`, `TIMESTAMPTZ` UTC, `VARCHAR` + `@Enumerated(EnumType.STRING)`).
- **`spring.jpa.open-in-view: false`:** Tránh mở session DB kéo dài sang tầng serialization và ngăn lỗi N+1 tiềm ẩn.
- **Múi giờ UTC:** Cấu hình `hibernate.jdbc.time_zone: UTC` đồng bộ với chuẩn `TIMESTAMPTZ` trong [database/README.md](../database/README.md).

---

## 4. Kiến trúc Bảo mật (Spring Security + JWT)

- **Stateless REST API & CORS:** `SessionCreationPolicy.STATELESS`, tắt CSRF cho JWT API, cấu hình CORS qua biến môi trường `CORS_ALLOWED_ORIGINS` (mặc định `http://localhost:3000,http://localhost:5173`).
- **Public vs Protected endpoints:**
  - Public: `POST /api/auth/login`, `/actuator/health`, `/actuator/info`.
  - Authenticated: `POST /api/auth/logout`, `GET /api/auth/me`, `POST /api/auth/change-password`.
  - `ADMIN` only: `/api/admin/users/**` (kiểm soát ở cả `SecurityFilterChain`, `@PreAuthorize("hasRole('ADMIN')")` trên Controller và Service).
- **Đăng xuất JWT (Revocation):** Mỗi JWT mang `jti` duy nhất; `POST /api/auth/logout` thu hồi `jti` vào `TokenBlacklistService` cho tới thời điểm `exp` và `JwtAuthenticationFilter` từ chối mọi token đã bị thu hồi.
- **Đối chiếu ánh xạ vai trò thực tế trong Database (`V1` & `V2`):**
  - Vai trò nghiệp vụ `ADMIN` ↔ `roles.role_code = 'ADMIN'`
  - Vai trò nghiệp vụ `MANAGER` ↔ `roles.role_code = 'MANAGER'` (được phân quyền theo tòa nhà trong `building_user_roles`)
  - Vai trò nghiệp vụ `STAFF` (nhân viên kế toán/vận hành tòa nhà) ↔ **`roles.role_code = 'ACCOUNTANT'`** (khớp 100% với seed `V1` và trigger `fn_validate_building_user_role()` ở `V2`)
  - Vai trò nghiệp vụ `RESIDENT` ↔ `roles.role_code = 'RESIDENT'`
- **Phân quyền ở tầng Service (`AccessControlService`):**
  - `requireBuildingAccess(userId, buildingId)`: `ADMIN` truy cập toàn hệ thống; `MANAGER`/`ACCOUNTANT` chỉ thao tác trên các tòa nhà có trong `building_user_roles`.
  - `requireApartmentAccess(userId, apartmentId)`: `RESIDENT` chỉ truy cập căn hộ đang sở hữu (`apartment_ownerships.valid_to IS NULL`) hoặc đang cư trú (`apartment_residents.resident_status = 'ACTIVE'`).
- **Bảo mật mật khẩu & Log:** Dùng `BCryptPasswordEncoder`; không lưu mật khẩu plaintext, không trả `password_hash` trong API response, không ghi JWT hoặc mật khẩu vào log.

---

## 5. Chiến lược Kiểm thử

- **Unit Test (JUnit 5 + Mockito):** Kiểm thử độc lập `JwtTokenProvider`, `JwtAuthenticationFilter`, các tầng `Service` và `Mapper` không phụ thuộc DB thật.
- **Context Test (`@SpringBootTest` với profile `test`):** Xác minh cấu hình Spring Boot, SecurityFilterChain và các Bean lõi khởi tạo thành công.
- **Integration Test (giai đoạn triển khai Entity/Service):** Chạy Flyway `V1`–`V6` + Hibernate `ddl-auto=validate` trực tiếp trên PostgreSQL 18 (hoặc Testcontainers PostgreSQL 18).
