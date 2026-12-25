-- =============================================================================
-- BlueMoon Development Seed Script (Repeatable & Transactional)
-- Target: PostgreSQL 18 (development / test database ONLY - NEVER run on prod)
-- Preserves: flyway_schema_history and V1 roles lookup table
-- Populates: ALL 15 business tables with consistent, realistic relational data
-- =============================================================================

BEGIN;

-- 1. Clean all business tables and reset identity sequences (preserve roles & flyway_schema_history)
TRUNCATE TABLE
    payment_webhook_events,
    payment_transactions,
    payment_orders,
    invoice_details,
    invoices,
    fee_types,
    apartment_residents,
    contracts,
    apartment_ownerships,
    residents,
    apartments,
    building_user_roles,
    buildings,
    user_roles,
    users
RESTART IDENTITY CASCADE;

-- 2. Users (10 accounts with real Spring Security BCrypt-10 hashes)
-- Passwords:
--   admin@bluemoon.vn      -> Admin@123
--   manager.a@bluemoon.vn  -> Manager@123
--   manager.b@bluemoon.vn  -> Manager@123
--   accountant@bluemoon.vn -> Accountant@123
--   resident*@bluemoon.vn / cu.dan.*@bluemoon.vn -> Resident@123
--   locked@bluemoon.vn     -> Locked@123
INSERT INTO users (email, password_hash, full_name, phone, status) VALUES
    ('admin@bluemoon.vn',      '$2a$10$0VPxdZPhQb1WUWQ3EEVyseOz8QpkHhGlYPOJnMei.KKCWkkmD1WL6', 'Quản trị viên Hệ thống',   '0901000001', 'ACTIVE'),
    ('manager.a@bluemoon.vn',  '$2a$10$M9poQyxdTF5KqYt43Nh6MecdAc2j42qE15uN5fJD8f6kwvrohxgim', 'Nguyễn Văn Quản Lý A-B',   '0901000002', 'ACTIVE'),
    ('manager.b@bluemoon.vn',  '$2a$10$M9poQyxdTF5KqYt43Nh6MecdAc2j42qE15uN5fJD8f6kwvrohxgim', 'Trần Thị Quản Lý C',       '0901000003', 'ACTIVE'),
    ('accountant@bluemoon.vn', '$2a$10$qy06vRop2cDNdusAw8D60.y56Vq.y7UI0NVoLwJE5pf94ucr4Vrau', 'Phạm Thu Kế Toán',         '0901000004', 'ACTIVE'),
    ('resident@bluemoon.vn',   '$2a$10$uIWpwrD8GwjAIni0h1On4Ot7V.9J7Krpr8qsd12pXz2Wu7hgM1Xze', 'Nguyễn Minh Anh',          '0912000101', 'ACTIVE'),
    ('cu.dan.a201@bluemoon.vn','$2a$10$uIWpwrD8GwjAIni0h1On4Ot7V.9J7Krpr8qsd12pXz2Wu7hgM1Xze', 'Lê Thu Hà',                '0912000201', 'ACTIVE'),
    ('cu.dan.b101@bluemoon.vn','$2a$10$uIWpwrD8GwjAIni0h1On4Ot7V.9J7Krpr8qsd12pXz2Wu7hgM1Xze', 'Phạm Đức Mạnh',            '0912000301', 'ACTIVE'),
    ('cu.dan.b302@bluemoon.vn','$2a$10$uIWpwrD8GwjAIni0h1On4Ot7V.9J7Krpr8qsd12pXz2Wu7hgM1Xze', 'Đỗ Thanh Tùng',            '0912000302', 'ACTIVE'),
    ('cu.dan.c501@bluemoon.vn','$2a$10$uIWpwrD8GwjAIni0h1On4Ot7V.9J7Krpr8qsd12pXz2Wu7hgM1Xze', 'Bùi Hải Yến',              '0912000501', 'ACTIVE'),
    ('locked@bluemoon.vn',     '$2a$10$l9hy1KuHj5MEbj4HK9v06evDR1uADZFeQPvYtAlGGnoBfMKqzD5J2', 'Tài khoản Bị Khóa',        '0901000999', 'LOCKED');

-- 3. Global User Roles (lookup role_id by role_code)
INSERT INTO user_roles (user_id, role_id)
SELECT u.user_id, r.role_id
FROM (VALUES
    ('admin@bluemoon.vn',       'ADMIN'),
    ('manager.a@bluemoon.vn',   'MANAGER'),
    ('manager.b@bluemoon.vn',   'MANAGER'),
    ('accountant@bluemoon.vn',  'ACCOUNTANT'),
    ('resident@bluemoon.vn',    'RESIDENT'),
    ('cu.dan.a201@bluemoon.vn', 'RESIDENT'),
    ('cu.dan.b101@bluemoon.vn', 'RESIDENT'),
    ('cu.dan.b302@bluemoon.vn', 'RESIDENT'),
    ('cu.dan.c501@bluemoon.vn', 'RESIDENT'),
    ('locked@bluemoon.vn',      'RESIDENT')
) AS m(email, role_code)
JOIN users u ON u.email = m.email
JOIN roles r ON r.role_code = m.role_code;

-- 4. Buildings (4 buildings: 3 ACTIVE with apartments + 1 MAINTENANCE empty building)
INSERT INTO buildings (building_code, building_name, address, status) VALUES
    ('BM-A', 'BlueMoon Sapphire A', '125 Xuân Thủy, Cầu Giấy, Hà Nội',       'ACTIVE'),
    ('BM-B', 'BlueMoon Ruby B',     '88 Phạm Hùng, Nam Từ Liêm, Hà Nội',     'ACTIVE'),
    ('BM-C', 'BlueMoon Diamond C',  '210 Lạc Long Quân, Tây Hồ, Hà Nội',     'ACTIVE'),
    ('BM-D', 'BlueMoon Emerald D',  '45 Nguyễn Trãi, Thanh Xuân, Hà Nội',    'MAINTENANCE');

-- 5. Building-Scoped Staff Assignments (building_user_roles)
INSERT INTO building_user_roles (building_id, user_id, role_id)
SELECT b.building_id, u.user_id, r.role_id
FROM (VALUES
    ('BM-A', 'manager.a@bluemoon.vn',  'MANAGER'),
    ('BM-B', 'manager.a@bluemoon.vn',  'MANAGER'),
    ('BM-C', 'manager.b@bluemoon.vn',  'MANAGER'),
    ('BM-A', 'accountant@bluemoon.vn', 'ACCOUNTANT'),
    ('BM-B', 'accountant@bluemoon.vn', 'ACCOUNTANT'),
    ('BM-C', 'accountant@bluemoon.vn', 'ACCOUNTANT')
) AS m(building_code, email, role_code)
JOIN buildings b ON b.building_code = m.building_code
JOIN users u ON u.email = m.email
JOIN roles r ON r.role_code = m.role_code;

-- 6. Apartments (15 units across BM-A, BM-B, BM-C; BM-D intentionally has 0 units)
INSERT INTO apartments (building_id, apartment_code, floor_number, area_m2, bedroom_count, status) VALUES
    -- BM-A (building_id = 1)
    (1, 'A101',  1,  78.50, 2, 'OCCUPIED'),
    (1, 'A102',  1,  65.00, 2, 'VACANT'),
    (1, 'A201',  2,  92.00, 3, 'OCCUPIED'),
    (1, 'A202',  2,  58.00, 1, 'VACANT'),
    (1, 'A801',  8, 110.00, 3, 'OCCUPIED'),
    (1, 'A1201', 12, 125.00, 4, 'MAINTENANCE'),
    -- BM-B (building_id = 2)
    (2, 'B101',  1,  72.00, 2, 'OCCUPIED'),
    (2, 'B102',  1,  68.00, 2, 'VACANT'),
    (2, 'B302',  3,  88.50, 3, 'OCCUPIED'),
    (2, 'B601',  6,  95.00, 3, 'VACANT'),
    (2, 'B1001', 10, 115.00, 3, 'OCCUPIED'),
    -- BM-C (building_id = 3)
    (3, 'C201',  2,  80.00, 2, 'VACANT'),
    (3, 'C501',  5, 105.00, 3, 'OCCUPIED'),
    (3, 'C902',  9,  76.00, 2, 'VACANT'),
    (3, 'C1501', 15, 140.00, 4, 'OCCUPIED');

-- 7. Residents (12 profiles: Owners, Tenants, Family Members; both linked & unlinked to users)
INSERT INTO residents (user_id, full_name, phone, email, date_of_birth, status) VALUES
    (5,    'Nguyễn Minh Anh',  '0912000101', 'resident@bluemoon.vn',    '1988-04-15', 'ACTIVE'),
    (NULL, 'Nguyễn Gia Bảo',   NULL,         NULL,                      '2016-09-20', 'ACTIVE'),
    (NULL, 'Trần Quốc Hùng',   '0913111222', 'hung.tran@example.vn',    '1979-11-05', 'ACTIVE'),
    (6,    'Lê Thu Hà',        '0912000201', 'cu.dan.a201@bluemoon.vn', '1993-07-12', 'ACTIVE'),
    (NULL, 'Lê Bảo Ngọc',      NULL,         NULL,                      '2019-02-28', 'ACTIVE'),
    (7,    'Phạm Đức Mạnh',    '0912000301', 'cu.dan.b101@bluemoon.vn', '1985-08-18', 'ACTIVE'),
    (NULL, 'Vũ Thị Lan',       '0914333444', 'lan.vu@example.vn',       '1987-12-03', 'ACTIVE'),
    (NULL, 'Hoàng Văn Dũng',   '0915555666', 'dung.hoang@example.vn',   '1976-03-22', 'ACTIVE'),
    (8,    'Đỗ Thanh Tùng',    '0912000302', 'cu.dan.b302@bluemoon.vn', '1991-06-14', 'ACTIVE'),
    (9,    'Bùi Hải Yến',      '0912000501', 'cu.dan.c501@bluemoon.vn', '1990-10-09', 'ACTIVE'),
    (NULL, 'Đặng Quang Khải',  '0916777888', 'khai.dang@example.vn',    '1982-01-30', 'ACTIVE'),
    (NULL, 'Ngô Phương Thảo',  '0917888999', 'thao.ngo@example.vn',     '1989-05-25', 'ACTIVE'),
    (NULL, 'Lý Minh Tuấn',     '0918999000', 'tuan.ly@example.vn',      '1994-11-11', 'ACTIVE');

-- 8. Apartment Ownerships (10 records: includes 60%+40% co-ownership & 1 historical ownership)
INSERT INTO apartment_ownerships (apartment_id, resident_id, ownership_share, valid_from, valid_to) VALUES
    (1,  3,  100.00, '2022-01-01', '2023-12-31'), -- Lịch sử chủ cũ căn A101
    (1,  1,  100.00, '2024-01-01', NULL),         -- Chủ hiện tại A101
    (3,  3,  100.00, '2023-06-01', NULL),         -- Chủ sở hữu A201 (cho thuê, không ở)
    (5,  11, 100.00, '2024-03-01', NULL),         -- Chủ sở hữu A801
    (7,  6,   60.00, '2024-05-01', NULL),         -- Đồng sở hữu 60% B101
    (7,  7,   40.00, '2024-05-01', NULL),         -- Đồng sở hữu 40% B101 (tổng = 100%)
    (9,  8,  100.00, '2023-09-01', NULL),         -- Chủ sở hữu B302 (cho thuê, không ở)
    (11, 11, 100.00, '2025-01-01', NULL),         -- Chủ sở hữu B1001
    (13, 10, 100.00, '2024-07-01', NULL),         -- Chủ sở hữu C501
    (15, 12, 100.00, '2025-02-01', NULL);         -- Chủ sở hữu C1501

-- 9. Lease Contracts (4 contracts: 2 ACTIVE, 1 EXPIRED, 1 DRAFT)
INSERT INTO contracts (apartment_id, lessor_resident_id, tenant_resident_id, contract_number, start_date, end_date, monthly_rent, deposit_amount, contract_status, notes) VALUES
    (3, 3, 4, 'HD-2026-A201', '2026-01-01', '2026-12-31', 15000000.00, 30000000.00, 'ACTIVE',  'Hợp đồng thuê căn hộ A201 năm 2026'),
    (9, 8, 9, 'HD-2026-B302', '2026-03-01', '2027-02-28', 14000000.00, 28000000.00, 'ACTIVE',  'Hợp đồng thuê căn hộ B302'),
    (3, 3, 9, 'HD-2025-A201', '2025-01-01', '2025-12-31', 13500000.00, 27000000.00, 'EXPIRED', 'Hợp đồng cũ đã hết hạn năm 2025'),
    (2, 1, 5, 'HD-2027-A102', '2027-01-01', '2027-12-31', 11000000.00, 22000000.00, 'DRAFT',   'Bản nháp hợp đồng dự kiến cho căn A102');

-- 10. Apartment Residents (12 records: OWNER, TENANT, FAMILY_MEMBER + 1 MOVED_OUT history)
INSERT INTO apartment_residents (apartment_id, resident_id, contract_id, relation_type, move_in_date, move_out_date, resident_status) VALUES
    (1,  1,  NULL, 'OWNER',         '2024-01-10', NULL,         'ACTIVE'),
    (1,  2,  NULL, 'FAMILY_MEMBER', '2024-01-10', NULL,         'ACTIVE'),
    (3,  9,  3,    'TENANT',        '2025-01-05', '2025-12-31', 'MOVED_OUT'), -- Lịch sử cư trú cũ A201
    (3,  4,  1,    'TENANT',        '2026-01-05', NULL,         'ACTIVE'),
    (3,  5,  NULL, 'FAMILY_MEMBER', '2026-01-05', NULL,         'ACTIVE'),
    (5,  11, NULL, 'OWNER',         '2024-03-15', NULL,         'ACTIVE'),
    (7,  6,  NULL, 'OWNER',         '2024-05-10', NULL,         'ACTIVE'),
    (7,  7,  NULL, 'OWNER',         '2024-05-10', NULL,         'ACTIVE'),
    (9,  9,  2,    'TENANT',        '2026-03-05', NULL,         'ACTIVE'),
    (11, 13, NULL, 'FAMILY_MEMBER', '2025-01-15', NULL,         'ACTIVE'),
    (13, 10, NULL, 'OWNER',         '2024-07-10', NULL,         'ACTIVE'),
    (15, 12, NULL, 'OWNER',         '2025-02-15', NULL,         'ACTIVE');

-- 11. Fee Types (6 fee types covering all 4 calculation methods, global & building-scoped)
INSERT INTO fee_types (building_id, fee_name, description, calculation_method, unit_price, effective_from, effective_to, is_active) VALUES
    (NULL, 'Phí quản lý chung cư',       'Phí vận hành tòa nhà tính theo m² căn hộ',          'PER_AREA',   12000.00,   '2025-01-01', NULL, TRUE),
    (NULL, 'Phí gửi xe ô tô',            'Phí gửi xe ô tô cố định hàng tháng',                'FIXED',      1200000.00, '2025-01-01', NULL, TRUE),
    (NULL, 'Phí vệ sinh môi trường',     'Thu gom rác và vệ sinh tính theo số nhân khẩu',     'PER_PERSON', 35000.00,   '2025-01-01', NULL, TRUE),
    (NULL, 'Tiền nước sinh hoạt',        'Tính theo chỉ số đồng hồ nước sử dụng (m³)',        'METERED',    15000.00,   '2025-01-01', NULL, TRUE),
    (1,    'Phí tiện ích bể bơi Tòa A',  'Gói tiện ích bể bơi & gym dành riêng cho Tòa A',    'FIXED',      300000.00,  '2026-01-01', NULL, TRUE),
    (3,    'Phí dịch vụ cao cấp Tòa C',  'Phí quản lý tiêu chuẩn cao cấp riêng Tòa C',        'PER_AREA',   16000.00,   '2026-01-01', NULL, TRUE);

-- 12. Invoices (9 invoices inserted initially as ISSUED / paid_amount=0 so trigger syncs total_amount)
INSERT INTO invoices (apartment_id, invoice_number, billing_period, issue_date, due_date, total_amount, paid_amount, invoice_status, notes) VALUES
    (1,  'INV-202610-A101', '2026-10-01', '2026-10-01', '2026-10-25', 0.00, 0.00, 'ISSUED', 'Hóa đơn dịch vụ tháng 10/2026 - Căn A101'),
    (1,  'INV-202611-A101', '2026-11-01', '2026-11-01', '2026-11-25', 0.00, 0.00, 'ISSUED', 'Hóa đơn dịch vụ tháng 11/2026 - Căn A101 (Thanh toán một phần)'),
    (1,  'INV-202612-A101', '2026-12-01', '2026-12-01', '2026-12-28', 0.00, 0.00, 'ISSUED', 'Hóa đơn dịch vụ tháng 12/2026 - Căn A101 (Chờ thanh toán)'),
    (3,  'INV-202611-A201', '2026-11-01', '2026-11-01', '2026-11-25', 0.00, 0.00, 'ISSUED', 'Hóa đơn dịch vụ tháng 11/2026 - Căn A201 (Quá hạn)'),
    (3,  'INV-202612-A201', '2026-12-01', '2026-12-01', '2026-12-28', 0.00, 0.00, 'ISSUED', 'Hóa đơn dịch vụ tháng 12/2026 - Căn A201'),
    (7,  'INV-202612-B101', '2026-12-01', '2026-12-01', '2026-12-28', 0.00, 0.00, 'ISSUED', 'Hóa đơn dịch vụ tháng 12/2026 - Căn B101'),
    (9,  'INV-202612-B302', '2026-12-01', '2026-12-01', '2026-12-28', 0.00, 0.00, 'ISSUED', 'Hóa đơn dịch vụ tháng 12/2026 - Căn B302'),
    (13, 'INV-202612-C501', '2026-12-01', '2026-12-01', '2026-12-28', 0.00, 0.00, 'ISSUED', 'Hóa đơn dịch vụ tháng 12/2026 - Căn C501'),
    (7,  'INV-202610-B101', '2026-10-01', '2026-10-01', '2026-10-25', 0.00, 0.00, 'ISSUED', 'Hóa đơn phát hành nhầm đã hủy');

-- 13. Invoice Details (Trigger trg_invoice_details__sync_total automatically updates invoices.total_amount)
INSERT INTO invoice_details (invoice_id, fee_type_id, fee_name_snapshot, calculation_method_snapshot, quantity, unit_price, amount, description) VALUES
    -- Invoice 1 (A101, Oct 2026): 942,000 + 70,000 + 180,000 = 1,192,000
    (1, 1, 'Phí quản lý chung cư',      'PER_AREA',   78.500, 12000.00,   942000.00, '78.5 m² x 12,000đ'),
    (1, 3, 'Phí vệ sinh môi trường',    'PER_PERSON',  2.000, 35000.00,    70000.00, '2 cư dân x 35,000đ'),
    (1, 4, 'Tiền nước sinh hoạt',       'METERED',    12.000, 15000.00,   180000.00, '12 m³ nước tháng 10'),
    -- Invoice 2 (A101, Nov 2026): 942,000 + 1,200,000 + 70,000 = 2,212,000
    (2, 1, 'Phí quản lý chung cư',      'PER_AREA',   78.500, 12000.00,   942000.00, '78.5 m² x 12,000đ'),
    (2, 2, 'Phí gửi xe ô tô',           'FIXED',       1.000, 1200000.00, 1200000.00, '1 xe ô tô tháng 11'),
    (2, 3, 'Phí vệ sinh môi trường',    'PER_PERSON',  2.000, 35000.00,    70000.00, '2 cư dân x 35,000đ'),
    -- Invoice 3 (A101, Dec 2026): 942,000 + 300,000 + 70,000 + 210,000 = 1,522,000
    (3, 1, 'Phí quản lý chung cư',      'PER_AREA',   78.500, 12000.00,   942000.00, '78.5 m² x 12,000đ'),
    (3, 5, 'Phí tiện ích bể bơi Tòa A', 'FIXED',       1.000, 300000.00,  300000.00, 'Gói tiện ích tháng 12'),
    (3, 3, 'Phí vệ sinh môi trường',    'PER_PERSON',  2.000, 35000.00,    70000.00, '2 cư dân x 35,000đ'),
    (3, 4, 'Tiền nước sinh hoạt',       'METERED',    14.000, 15000.00,   210000.00, '14 m³ nước tháng 12'),
    -- Invoice 4 (A201, Nov 2026 - Overdue): 1,104,000 + 70,000 = 1,174,000
    (4, 1, 'Phí quản lý chung cư',      'PER_AREA',   92.000, 12000.00,  1104000.00, '92 m² x 12,000đ'),
    (4, 3, 'Phí vệ sinh môi trường',    'PER_PERSON',  2.000, 35000.00,    70000.00, '2 cư dân x 35,000đ'),
    -- Invoice 5 (A201, Dec 2026): 1,104,000 + 150,000 = 1,254,000
    (5, 1, 'Phí quản lý chung cư',      'PER_AREA',   92.000, 12000.00,  1104000.00, '92 m² x 12,000đ'),
    (5, 4, 'Tiền nước sinh hoạt',       'METERED',    10.000, 15000.00,   150000.00, '10 m³ nước tháng 12'),
    -- Invoice 6 (B101, Dec 2026): 864,000 + 1,200,000 + 70,000 = 2,134,000
    (6, 1, 'Phí quản lý chung cư',      'PER_AREA',   72.000, 12000.00,   864000.00, '72 m² x 12,000đ'),
    (6, 2, 'Phí gửi xe ô tô',           'FIXED',       1.000, 1200000.00, 1200000.00, '1 xe ô tô tháng 12'),
    (6, 3, 'Phí vệ sinh môi trường',    'PER_PERSON',  2.000, 35000.00,    70000.00, '2 cư dân x 35,000đ'),
    -- Invoice 7 (B302, Dec 2026): 1,062,000 + 35,000 = 1,097,000
    (7, 1, 'Phí quản lý chung cư',      'PER_AREA',   88.500, 12000.00,  1062000.00, '88.5 m² x 12,000đ'),
    (7, 3, 'Phí vệ sinh môi trường',    'PER_PERSON',  1.000, 35000.00,    35000.00, '1 cư dân x 35,000đ'),
    -- Invoice 8 (C501, Dec 2026): 1,680,000 + 35,000 = 1,715,000
    (8, 6, 'Phí dịch vụ cao cấp Tòa C', 'PER_AREA',  105.000, 16000.00,  1680000.00, '105 m² x 16,000đ'),
    (8, 3, 'Phí vệ sinh môi trường',    'PER_PERSON',  1.000, 35000.00,    35000.00, '1 cư dân x 35,000đ'),
    -- Invoice 9 (B101, Oct 2026 - Cancelled): 864,000
    (9, 1, 'Phí quản lý chung cư',      'PER_AREA',   72.000, 12000.00,   864000.00, 'Hóa đơn hủy');

-- 14. Sandbox Payment Orders (clearly tagged SEED-SANDBOX, no real-money settlement)
INSERT INTO payment_orders (invoice_id, user_id, order_code, amount, payment_method, payment_status, idempotency_key) VALUES
    (1, 5, 'BM-SEED-SANDBOX-001', 1192000.00, 'VNPAY',  'SUCCEEDED', 'seed-idem-202610-a101-full'),
    (2, 5, 'BM-SEED-SANDBOX-002', 1000000.00, 'VNPAY',  'FAILED',    'seed-idem-202611-a101-retry1'),
    (2, 5, 'BM-SEED-SANDBOX-003', 1000000.00, 'VNPAY',  'SUCCEEDED', 'seed-idem-202611-a101-part1'),
    (5, 6, 'BM-SEED-SANDBOX-004', 1254000.00, 'VIETQR', 'SUCCEEDED', 'seed-idem-202612-a201-full'),
    (6, 7, 'BM-SEED-SANDBOX-005', 1000000.00, 'VNPAY',  'SUCCEEDED', 'seed-idem-202612-b101-part1'),
    (8, 9, 'BM-SEED-SANDBOX-006', 1715000.00, 'VNPAY',  'SUCCEEDED', 'seed-idem-202612-c501-full'),
    (7, 8, 'BM-SEED-SANDBOX-007', 1097000.00, 'VNPAY',  'PENDING',   'seed-idem-202612-b302-pending');

-- 15. Sandbox Payment Transactions (linked 1:1 to payment_orders, sanitized JSONB)
INSERT INTO payment_transactions (payment_order_id, provider_transaction_id, provider, amount, transaction_status, response_code, response_message, raw_response) VALUES
    (1, 'SEED_VNP_20261015001',    'VNPAY',  1192000.00, 'SUCCEEDED', '00', 'Sandbox seed confirmed', '{"sandboxSeed":true,"vnp_ResponseCode":"00"}'::jsonb),
    (2, 'SEED_VNP_20261110002',    'VNPAY',  1000000.00, 'FAILED',    '24', 'Sandbox seed cancelled by user', '{"sandboxSeed":true,"vnp_ResponseCode":"24"}'::jsonb),
    (3, 'SEED_VNP_20261112003',    'VNPAY',  1000000.00, 'SUCCEEDED', '00', 'Sandbox seed partial confirmed', '{"sandboxSeed":true,"vnp_ResponseCode":"00"}'::jsonb),
    (4, 'SEED_VIETQR_20261210004', 'VIETQR', 1254000.00, 'SUCCEEDED', '00', 'Sandbox seed VietQR confirmed', '{"sandboxSeed":true,"status":"SUCCEEDED"}'::jsonb),
    (5, 'SEED_VNP_20261211005',    'VNPAY',  1000000.00, 'SUCCEEDED', '00', 'Sandbox seed partial confirmed', '{"sandboxSeed":true,"vnp_ResponseCode":"00"}'::jsonb),
    (6, 'SEED_VNP_20261212006',    'VNPAY',  1715000.00, 'SUCCEEDED', '00', 'Sandbox seed confirmed', '{"sandboxSeed":true,"vnp_ResponseCode":"00"}'::jsonb),
    (7, NULL,                      'VNPAY',  1097000.00, 'PENDING',   NULL, 'Awaiting sandbox checkout', '{"sandboxSeed":true,"status":"PENDING"}'::jsonb);

-- 16. Sandbox Webhook Events (sanitized JSONB, matching settled/failed sandbox orders)
INSERT INTO payment_webhook_events (provider, provider_event_id, payment_order_id, event_type, processing_status, processed_at, payload) VALUES
    ('VNPAY',  'SEED-EVT-VNP-001',    1, 'PAYMENT_SUCCEEDED', 'PROCESSED', CURRENT_TIMESTAMP, '{"sandboxSeed":true,"orderCode":"BM-SEED-SANDBOX-001","vnp_ResponseCode":"00"}'::jsonb),
    ('VNPAY',  'SEED-EVT-VNP-002',    2, 'PAYMENT_FAILED',    'PROCESSED', CURRENT_TIMESTAMP, '{"sandboxSeed":true,"orderCode":"BM-SEED-SANDBOX-002","vnp_ResponseCode":"24"}'::jsonb),
    ('VNPAY',  'SEED-EVT-VNP-003',    3, 'PAYMENT_SUCCEEDED', 'PROCESSED', CURRENT_TIMESTAMP, '{"sandboxSeed":true,"orderCode":"BM-SEED-SANDBOX-003","vnp_ResponseCode":"00"}'::jsonb),
    ('VIETQR', 'SEED-EVT-VIETQR-004', 4, 'PAYMENT_SUCCEEDED', 'PROCESSED', CURRENT_TIMESTAMP, '{"sandboxSeed":true,"orderCode":"BM-SEED-SANDBOX-004","status":"SUCCEEDED"}'::jsonb),
    ('VNPAY',  'SEED-EVT-VNP-005',    5, 'PAYMENT_SUCCEEDED', 'PROCESSED', CURRENT_TIMESTAMP, '{"sandboxSeed":true,"orderCode":"BM-SEED-SANDBOX-005","vnp_ResponseCode":"00"}'::jsonb),
    ('VNPAY',  'SEED-EVT-VNP-006',    6, 'PAYMENT_SUCCEEDED', 'PROCESSED', CURRENT_TIMESTAMP, '{"sandboxSeed":true,"orderCode":"BM-SEED-SANDBOX-006","vnp_ResponseCode":"00"}'::jsonb);

-- 17. Synchronize invoice paid_amount and invoice_status to match SUCCEEDED sandbox payments
UPDATE invoices SET paid_amount = 1192000.00, invoice_status = 'PAID'      WHERE invoice_id = 1;
UPDATE invoices SET paid_amount = 1000000.00, invoice_status = 'PARTIAL'   WHERE invoice_id = 2;
UPDATE invoices SET paid_amount = 1254000.00, invoice_status = 'PAID'      WHERE invoice_id = 5;
UPDATE invoices SET paid_amount = 1000000.00, invoice_status = 'PARTIAL'   WHERE invoice_id = 6;
UPDATE invoices SET paid_amount = 1715000.00, invoice_status = 'PAID'      WHERE invoice_id = 8;
UPDATE invoices SET paid_amount = 0.00,       invoice_status = 'CANCELLED' WHERE invoice_id = 9;

COMMIT;
