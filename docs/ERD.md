# Sơ đồ Quan hệ Thực thể (ERD) — Dự án BlueMoon

Tài liệu này mô tả sơ đồ quan hệ thực thể (ERD) đầy đủ cho **16 bảng** đã triển khai trên PostgreSQL 18 của dự án **BlueMoon** (`V1` – `V6`), đồng bộ với [DATABASE_DESIGN.md](DATABASE_DESIGN.md) và [DATA_DICTIONARY.md](DATA_DICTIONARY.md).

---

## 1. Phạm vi đã triển khai (V1 – V6)

| Migration | Nhóm nghiệp vụ | Các bảng |
|---|---|---|
| `V1__create_users_and_roles.sql` | IAM (Tài khoản & Phân quyền) | `users`, `roles`, `user_roles` |
| `V2__create_buildings_and_apartments.sql` | Tòa nhà, Căn hộ & Phân quyền theo tòa nhà | `buildings`, `apartments`, `building_user_roles` |
| `V3__create_residents.sql` | Hồ sơ cư dân | `residents` |
| `V4__create_ownerships_contracts_and_apartment_residents.sql` | Sở hữu, Hợp đồng thuê & Cư trú | `apartment_ownerships`, `contracts`, `apartment_residents` |
| `V5__create_fee_types_and_invoices.sql` | Biểu phí, Hóa đơn & Chi tiết snapshot | `fee_types`, `invoices`, `invoice_details` |
| `V6__create_online_payments.sql` | Thanh toán trực tuyến & Webhook/IPN | `payment_orders`, `payment_transactions`, `payment_webhook_events` |

---

## 2. Sơ đồ ERD Chi tiết (16 bảng V1 – V6)

```mermaid
erDiagram
    USERS {
        bigint user_id PK
        varchar email UK
        varchar password_hash
        varchar full_name
        varchar phone
        varchar status
        timestamptz created_at
        timestamptz updated_at
    }

    ROLES {
        bigint role_id PK
        varchar role_code UK
        varchar role_name
        varchar description
    }

    USER_ROLES {
        bigint user_id PK,FK
        bigint role_id PK,FK
        timestamptz assigned_at
    }

    BUILDINGS {
        bigint building_id PK
        varchar building_code UK
        varchar building_name
        varchar address
        varchar status
        timestamptz created_at
        timestamptz updated_at
    }

    APARTMENTS {
        bigint apartment_id PK
        bigint building_id FK
        varchar apartment_code
        integer floor_number
        numeric area_m2
        integer bedroom_count
        varchar status
        timestamptz created_at
        timestamptz updated_at
    }

    BUILDING_USER_ROLES {
        bigint building_id PK,FK
        bigint user_id PK,FK
        bigint role_id PK,FK
        timestamptz assigned_at
    }

    RESIDENTS {
        bigint resident_id PK
        bigint user_id FK,UK
        varchar full_name
        varchar phone
        varchar email
        date date_of_birth
        varchar status
        timestamptz created_at
        timestamptz updated_at
    }

    APARTMENT_OWNERSHIPS {
        bigint ownership_id PK
        bigint apartment_id FK
        bigint resident_id FK
        numeric ownership_share
        date valid_from
        date valid_to
        timestamptz created_at
        timestamptz updated_at
    }

    CONTRACTS {
        bigint contract_id PK
        bigint apartment_id FK
        bigint lessor_resident_id FK
        bigint tenant_resident_id FK
        varchar contract_number UK
        date start_date
        date end_date
        numeric monthly_rent
        numeric deposit_amount
        varchar contract_status
        text notes
        timestamptz created_at
        timestamptz updated_at
    }

    APARTMENT_RESIDENTS {
        bigint apartment_resident_id PK
        bigint apartment_id FK
        bigint resident_id FK
        bigint contract_id FK
        varchar relation_type
        date move_in_date
        date move_out_date
        varchar resident_status
        timestamptz created_at
        timestamptz updated_at
    }

    FEE_TYPES {
        bigint fee_type_id PK
        bigint building_id FK
        varchar fee_name
        varchar description
        varchar calculation_method
        numeric unit_price
        date effective_from
        date effective_to
        boolean is_active
        timestamptz created_at
        timestamptz updated_at
    }

    INVOICES {
        bigint invoice_id PK
        bigint apartment_id FK
        varchar invoice_number UK
        date billing_period
        date issue_date
        date due_date
        numeric total_amount
        numeric paid_amount
        varchar invoice_status
        text notes
        timestamptz created_at
        timestamptz updated_at
    }

    INVOICE_DETAILS {
        bigint invoice_detail_id PK
        bigint invoice_id FK
        bigint fee_type_id FK
        varchar fee_name_snapshot
        varchar calculation_method_snapshot
        numeric quantity
        numeric unit_price
        numeric amount
        varchar description
    }

    PAYMENT_ORDERS {
        bigint payment_order_id PK
        bigint invoice_id FK
        bigint user_id FK
        varchar order_code UK
        numeric amount
        varchar payment_method
        varchar payment_status
        varchar idempotency_key UK
        timestamptz created_at
        timestamptz updated_at
    }

    PAYMENT_TRANSACTIONS {
        bigint transaction_id PK
        bigint payment_order_id FK
        varchar provider_transaction_id UK
        varchar provider
        numeric amount
        varchar transaction_status
        timestamptz transaction_time
        varchar response_code
        varchar response_message
        jsonb raw_response
        timestamptz created_at
        timestamptz updated_at
    }

    PAYMENT_WEBHOOK_EVENTS {
        bigint webhook_event_id PK
        varchar provider
        varchar provider_event_id
        bigint payment_order_id FK
        varchar event_type
        varchar processing_status
        timestamptz received_at
        timestamptz processed_at
        jsonb payload
    }

    USERS ||--o{ USER_ROLES : has_global_roles
    ROLES ||--o{ USER_ROLES : granted_in
    USERS |o--o| RESIDENTS : optional_1_to_1_link

    BUILDINGS ||--o{ APARTMENTS : contains
    BUILDINGS ||--o{ BUILDING_USER_ROLES : scoped_to
    USERS ||--o{ BUILDING_USER_ROLES : assigned_to_building
    ROLES ||--o{ BUILDING_USER_ROLES : grants_staff_role

    APARTMENTS ||--o{ APARTMENT_OWNERSHIPS : owned_by
    RESIDENTS ||--o{ APARTMENT_OWNERSHIPS : holds_share
    APARTMENTS ||--o{ CONTRACTS : leased_under
    RESIDENTS ||--o{ CONTRACTS : lessor
    RESIDENTS ||--o{ CONTRACTS : tenant
    APARTMENTS ||--o{ APARTMENT_RESIDENTS : occupied_by
    RESIDENTS ||--o{ APARTMENT_RESIDENTS : resides_in
    CONTRACTS |o--o{ APARTMENT_RESIDENTS : authorizes

    BUILDINGS |o--o{ FEE_TYPES : defines_pricing
    APARTMENTS ||--o{ INVOICES : billed_to
    INVOICES ||--|{ INVOICE_DETAILS : contains
    FEE_TYPES ||--o{ INVOICE_DETAILS : referenced_by

    INVOICES ||--o{ PAYMENT_ORDERS : paid_via
    USERS ||--o{ PAYMENT_ORDERS : initiates
    PAYMENT_ORDERS ||--o{ PAYMENT_TRANSACTIONS : attempts
    PAYMENT_ORDERS |o--o{ PAYMENT_WEBHOOK_EVENTS : receives_ipn
```

---

## 3. Tóm tắt Quan hệ & Quy tắc Nghiệp vụ Chính

1. **Tài khoản & Cư dân (`users`, `roles`, `user_roles`, `residents`):**
   - `users` và `residents` tách biệt độc lập; `residents.user_id` là tùy chọn (`NULLABLE`, `UNIQUE`, `ON DELETE SET NULL`).
   - `building_user_roles` chỉ cho phép gán `MANAGER` và `ACCOUNTANT` theo từng tòa nhà.
2. **Sở hữu, Hợp đồng & Cư trú (`apartment_ownerships`, `contracts`, `apartment_residents`):**
   - Tách biệt hoàn toàn **quyền sở hữu** (`apartment_ownerships`) với **quyền cư trú** (`apartment_residents`).
   - Tổng `ownership_share` các bản ghi chồng lấn trên cùng căn hộ không vượt quá `100%` (khóa dòng `apartments ... FOR UPDATE` trong trigger).
   - Không chồng lấn khoảng thời gian sở hữu của cùng một `(apartment_id, resident_id)`, không chồng lấn hợp đồng `ACTIVE` trên cùng căn hộ, và không chồng lấn cư trú của cùng một `resident_id` nhờ Exclusion Constraint (`btree_gist`).
   - `apartment_residents.contract_id` (khi khác `NULL`) được kiểm tra thuộc đúng `apartment_id` và đúng `tenant_resident_id` / `lessor_resident_id` tương ứng.
3. **Biểu phí & Hóa đơn (`fee_types`, `invoices`, `invoice_details`):**
   - `fee_types.building_id = NULL` là phí chung toàn hệ thống; khác `NULL` là biểu phí riêng của tòa nhà.
   - `invoice_details` lưu snapshot `fee_name_snapshot`, `calculation_method_snapshot`, `unit_price`, `amount`; cập nhật bảng giá không bao giờ làm đổi hóa đơn cũ.
   - Cho phép nhiều hóa đơn trong cùng kỳ `(apartment_id, billing_period)`, phân biệt bằng `UNIQUE(invoice_number)`; trigger tự đồng bộ `invoices.total_amount = SUM(invoice_details.amount)` và khóa chỉnh sửa khi hóa đơn đã phát sinh thanh toán hoặc đã hoàn tất/hủy.
4. **Thanh toán trực tuyến (`payment_orders`, `payment_transactions`, `payment_webhook_events`):**
   - Một `invoice` có thể có nhiều `payment_orders` (hỗ trợ thanh toán một phần); một `payment_order` có thể có nhiều `payment_transactions` (nhiều lần thử), nhưng tối đa 1 `SUCCEEDED` (`uidx_payment_transactions__one_succeeded_per_order`).
   - Chống tạo trùng đơn bằng `UNIQUE(idempotency_key)`, chống trùng giao dịch cổng bằng `uidx_payment_transactions__provider_tx_id`, chống xử lý trùng webhook bằng `UNIQUE(provider, provider_event_id)`.
