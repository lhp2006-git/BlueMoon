-- =============================================================================
-- Seed:    02_sample_domain_seed.sql
-- Project: BlueMoon Apartment Management System
-- Engine:  PostgreSQL 18
-- Scope:   Development/test sample data covering V1-V6 business scenarios:
--          - Single-owner apartment (A101)
--          - Co-owned apartment 60%/40% (A102)
--          - Non-resident owner renting out apartment (A201)
--          - Tenant + family member residency (A201)
--          - Expired historical lease + Active lease (A201)
--          - Fee types: FIXED, PER_AREA, PER_PERSON, METERED (global & per-building)
--          - Invoices: ISSUED (unpaid), PARTIAL, PAID
--          - Payment orders: SUCCEEDED, FAILED
--          - Webhook events: valid PROCESSED + idempotent duplicate guard
-- Security: Uses synthetic non-real BCrypt placeholder hashes; no card/CVV data.
-- =============================================================================

BEGIN;

-- 1. Sample Users (synthetic dev placeholder hash; never real passwords)
INSERT INTO users (email, password_hash, full_name, phone, status)
VALUES
    ('manager.a@bluemoon.local',    '$2a$10$DevPlaceholderHashOnlyNotARealPassword123456789012345', 'Nguyen Quan Ly',   '0901000001', 'ACTIVE'),
    ('accountant.a@bluemoon.local', '$2a$10$DevPlaceholderHashOnlyNotARealPassword123456789012345', 'Tran Ke Toan',     '0901000002', 'ACTIVE'),
    ('owner1@bluemoon.local',       '$2a$10$DevPlaceholderHashOnlyNotARealPassword123456789012345', 'Le Chu So Huu 1',  '0902000001', 'ACTIVE'),
    ('tenant1@bluemoon.local',      '$2a$10$DevPlaceholderHashOnlyNotARealPassword123456789012345', 'Pham Nguoi Thue',  '0903000001', 'ACTIVE')
ON CONFLICT (email) DO NOTHING;

-- Assign global roles
INSERT INTO user_roles (user_id, role_id)
SELECT u.user_id, r.role_id
FROM (VALUES
    ('manager.a@bluemoon.local',    'MANAGER'),
    ('accountant.a@bluemoon.local', 'ACCOUNTANT'),
    ('owner1@bluemoon.local',       'RESIDENT'),
    ('tenant1@bluemoon.local',      'RESIDENT')
) AS m(email, role_code)
JOIN users u ON u.email = m.email
JOIN roles r ON r.role_code = m.role_code
ON CONFLICT (user_id, role_id) DO NOTHING;

-- 2. Sample Buildings & Apartments
INSERT INTO buildings (building_code, building_name, address, status)
VALUES
    ('BM-A', 'BlueMoon Tower A', '123 Nguyen Trai, Thanh Xuan, Ha Noi', 'ACTIVE'),
    ('BM-B', 'BlueMoon Tower B', '125 Nguyen Trai, Thanh Xuan, Ha Noi', 'ACTIVE')
ON CONFLICT (building_code) DO NOTHING;

-- Building-scoped staff assignments (MANAGER & ACCOUNTANT)
INSERT INTO building_user_roles (building_id, user_id, role_id)
SELECT b.building_id, u.user_id, r.role_id
FROM (VALUES
    ('BM-A', 'manager.a@bluemoon.local',    'MANAGER'),
    ('BM-B', 'manager.a@bluemoon.local',    'MANAGER'),
    ('BM-A', 'accountant.a@bluemoon.local', 'ACCOUNTANT')
) AS s(bcode, email, rcode)
JOIN buildings b ON b.building_code = s.bcode
JOIN users u ON u.email = s.email
JOIN roles r ON r.role_code = s.rcode
ON CONFLICT (building_id, user_id, role_id) DO NOTHING;

INSERT INTO apartments (building_id, apartment_code, floor_number, area_m2, bedroom_count, status)
SELECT b.building_id, a.code, a.floor, a.area, a.beds, a.st
FROM (VALUES
    ('BM-A', 'A101', 1, 75.00, 2, 'OCCUPIED'), -- Single owner living in apartment
    ('BM-A', 'A102', 1, 90.00, 3, 'OCCUPIED'), -- Co-owned (60% + 40%)
    ('BM-A', 'A201', 2, 68.50, 2, 'OCCUPIED')  -- Non-resident owner renting to tenant + family
) AS a(bcode, code, floor, area, beds, st)
JOIN buildings b ON b.building_code = a.bcode
ON CONFLICT (building_id, apartment_code) DO NOTHING;

-- 3. Sample Residents (mix of linked to users and standalone without user account)
INSERT INTO residents (user_id, full_name, phone, email, date_of_birth, status)
VALUES
    ((SELECT user_id FROM users WHERE email = 'owner1@bluemoon.local'),  'Le Chu So Huu 1',     '0902000001', 'owner1@bluemoon.local',  DATE '1982-03-10', 'ACTIVE'),
    (NULL,                                                                'Hoang Dong So Huu A', '0902000002', 'coowner.a@example.com',  DATE '1980-06-15', 'ACTIVE'),
    (NULL,                                                                'Hoang Dong So Huu B', '0902000003', 'coowner.b@example.com',  DATE '1983-08-20', 'ACTIVE'),
    (NULL,                                                                'Do Chu Nha Cho Thue', '0902000004', 'landlord@example.com',   DATE '1975-11-05', 'ACTIVE'),
    ((SELECT user_id FROM users WHERE email = 'tenant1@bluemoon.local'), 'Pham Nguoi Thue',     '0903000001', 'tenant1@bluemoon.local', DATE '1992-05-18', 'ACTIVE'),
    (NULL,                                                                'Pham Thanh Vien GD',  '0903000002', NULL,                     DATE '1994-09-22', 'ACTIVE'),
    (NULL,                                                                'Vu Khach Thue Cu',    '0903000009', 'oldtenant@example.com',  DATE '1989-02-14', 'INACTIVE');

-- 4. Apartment Ownerships
-- A101: Single owner (100%)
INSERT INTO apartment_ownerships (apartment_id, resident_id, ownership_share, valid_from, valid_to)
SELECT a.apartment_id, r.resident_id, 100.00, DATE '2024-01-01', NULL
FROM apartments a, residents r
WHERE a.apartment_code = 'A101' AND r.full_name = 'Le Chu So Huu 1';

-- A102: Co-owners (60% + 40% = 100%)
INSERT INTO apartment_ownerships (apartment_id, resident_id, ownership_share, valid_from, valid_to)
SELECT a.apartment_id, r.resident_id, 60.00, DATE '2024-02-01', NULL
FROM apartments a, residents r
WHERE a.apartment_code = 'A102' AND r.full_name = 'Hoang Dong So Huu A';

INSERT INTO apartment_ownerships (apartment_id, resident_id, ownership_share, valid_from, valid_to)
SELECT a.apartment_id, r.resident_id, 40.00, DATE '2024-02-01', NULL
FROM apartments a, residents r
WHERE a.apartment_code = 'A102' AND r.full_name = 'Hoang Dong So Huu B';

-- A201: Non-resident owner (100%, does NOT reside in A201)
INSERT INTO apartment_ownerships (apartment_id, resident_id, ownership_share, valid_from, valid_to)
SELECT a.apartment_id, r.resident_id, 100.00, DATE '2023-01-01', NULL
FROM apartments a, residents r
WHERE a.apartment_code = 'A201' AND r.full_name = 'Do Chu Nha Cho Thue';

-- 5. Lease Contracts on A201 (1 EXPIRED historical lease + 1 ACTIVE lease)
INSERT INTO contracts (
    apartment_id, lessor_resident_id, tenant_resident_id,
    contract_number, start_date, end_date,
    monthly_rent, deposit_amount, contract_status, notes
)
SELECT
    (SELECT apartment_id FROM apartments WHERE apartment_code = 'A201'),
    (SELECT resident_id FROM residents WHERE full_name = 'Do Chu Nha Cho Thue'),
    (SELECT resident_id FROM residents WHERE full_name = 'Vu Khach Thue Cu'),
    'HD-A201-2024-01', DATE '2024-01-01', DATE '2025-12-31',
    11000000.00, 22000000.00, 'EXPIRED', 'Hop dong thue cu da het han';

INSERT INTO contracts (
    apartment_id, lessor_resident_id, tenant_resident_id,
    contract_number, start_date, end_date,
    monthly_rent, deposit_amount, contract_status, notes
)
SELECT
    (SELECT apartment_id FROM apartments WHERE apartment_code = 'A201'),
    (SELECT resident_id FROM residents WHERE full_name = 'Do Chu Nha Cho Thue'),
    (SELECT resident_id FROM residents WHERE full_name = 'Pham Nguoi Thue'),
    'HD-A201-2026-01', DATE '2026-01-01', DATE '2027-12-31',
    12500000.00, 25000000.00, 'ACTIVE', 'Hop dong thue hien tai con hieu luc';

-- 6. Apartment Residents (actual occupancy, distinct from ownership)
-- A101: Owner lives in A101
INSERT INTO apartment_residents (apartment_id, resident_id, contract_id, relation_type, move_in_date, move_out_date, resident_status)
SELECT a.apartment_id, r.resident_id, NULL, 'OWNER', DATE '2024-01-15', NULL, 'ACTIVE'
FROM apartments a, residents r
WHERE a.apartment_code = 'A101' AND r.full_name = 'Le Chu So Huu 1';

-- A102: Both co-owners live in A102
INSERT INTO apartment_residents (apartment_id, resident_id, contract_id, relation_type, move_in_date, move_out_date, resident_status)
SELECT a.apartment_id, r.resident_id, NULL, 'OWNER', DATE '2024-02-10', NULL, 'ACTIVE'
FROM apartments a, residents r
WHERE a.apartment_code = 'A102' AND r.full_name IN ('Hoang Dong So Huu A', 'Hoang Dong So Huu B');

-- A201: Historical tenant moved out + Current tenant under ACTIVE contract + Family member without separate contract
INSERT INTO apartment_residents (apartment_id, resident_id, contract_id, relation_type, move_in_date, move_out_date, resident_status)
SELECT
    (SELECT apartment_id FROM apartments WHERE apartment_code = 'A201'),
    (SELECT resident_id FROM residents WHERE full_name = 'Vu Khach Thue Cu'),
    (SELECT contract_id FROM contracts WHERE contract_number = 'HD-A201-2024-01'),
    'TENANT', DATE '2024-01-01', DATE '2025-12-31', 'MOVED_OUT';

INSERT INTO apartment_residents (apartment_id, resident_id, contract_id, relation_type, move_in_date, move_out_date, resident_status)
SELECT
    (SELECT apartment_id FROM apartments WHERE apartment_code = 'A201'),
    (SELECT resident_id FROM residents WHERE full_name = 'Pham Nguoi Thue'),
    (SELECT contract_id FROM contracts WHERE contract_number = 'HD-A201-2026-01'),
    'TENANT', DATE '2026-01-01', NULL, 'ACTIVE';

INSERT INTO apartment_residents (apartment_id, resident_id, contract_id, relation_type, move_in_date, move_out_date, resident_status)
SELECT
    (SELECT apartment_id FROM apartments WHERE apartment_code = 'A201'),
    (SELECT resident_id FROM residents WHERE full_name = 'Pham Thanh Vien GD'),
    NULL,
    'FAMILY_MEMBER', DATE '2026-01-01', NULL, 'ACTIVE';

-- 7. Fee Types (FIXED, PER_AREA, PER_PERSON, METERED — global & per-building)
INSERT INTO fee_types (building_id, fee_name, description, calculation_method, unit_price, effective_from, effective_to, is_active)
VALUES
    ((SELECT building_id FROM buildings WHERE building_code = 'BM-A'), 'Phi quan ly toa A',  'Phi quan ly van hanh theo m2 toa A', 'PER_AREA',   12000.00,  DATE '2026-01-01', NULL, TRUE),
    (NULL,                                                              'Phi gui xe may',     'Phi gui xe may co dinh hang thang',  'FIXED',      120000.00, DATE '2026-01-01', NULL, TRUE),
    (NULL,                                                              'Phi ve sinh',        'Phi ve sinh tinh theo dau nguoi',    'PER_PERSON', 30000.00,  DATE '2026-01-01', NULL, TRUE),
    (NULL,                                                              'Tien nuoc sinh hoat','Tinh theo chi so dong ho nuoc (m3)', 'METERED',    15000.00,  DATE '2026-01-01', NULL, TRUE);

-- 8. Invoices (ISSUED unpaid, PARTIAL, PAID) — total_amount auto-synced by trigger
-- 8a. A101 — PAID invoice (2026-11)
INSERT INTO invoices (apartment_id, invoice_number, billing_period, issue_date, due_date, total_amount, paid_amount, invoice_status, notes)
VALUES (
    (SELECT apartment_id FROM apartments WHERE apartment_code = 'A101'),
    'INV-202611-A101-01', DATE '2026-11-01', DATE '2026-11-01', DATE '2026-11-15',
    0.00, 0.00, 'ISSUED', 'Hoa don thang 11/2026 - da thanh toan du'
);

INSERT INTO invoice_details (invoice_id, fee_type_id, fee_name_snapshot, calculation_method_snapshot, quantity, unit_price, amount, description)
SELECT
    (SELECT invoice_id FROM invoices WHERE invoice_number = 'INV-202611-A101-01'),
    ft.fee_type_id, ft.fee_name, ft.calculation_method,
    v.qty, ft.unit_price, ROUND(v.qty * ft.unit_price, 2), v.descr
FROM (VALUES
    ('Phi quan ly toa A',   75.00, '75 m2 x 12,000 VND'),
    ('Phi gui xe may',       1.00, '1 xe may'),
    ('Tien nuoc sinh hoat', 10.00, '10 m3 nuoc')
) AS v(fname, qty, descr)
JOIN fee_types ft ON ft.fee_name = v.fname;
-- Total = 900,000 + 120,000 + 150,000 = 1,170,000

-- 8b. A201 — PARTIAL invoice (2026-12)
INSERT INTO invoices (apartment_id, invoice_number, billing_period, issue_date, due_date, total_amount, paid_amount, invoice_status, notes)
VALUES (
    (SELECT apartment_id FROM apartments WHERE apartment_code = 'A201'),
    'INV-202612-A201-01', DATE '2026-12-01', DATE '2026-12-01', DATE '2026-12-20',
    0.00, 0.00, 'ISSUED', 'Hoa don thang 12/2026 - thanh toan mot phan'
);

INSERT INTO invoice_details (invoice_id, fee_type_id, fee_name_snapshot, calculation_method_snapshot, quantity, unit_price, amount, description)
SELECT
    (SELECT invoice_id FROM invoices WHERE invoice_number = 'INV-202612-A201-01'),
    ft.fee_type_id, ft.fee_name, ft.calculation_method,
    v.qty, ft.unit_price, ROUND(v.qty * ft.unit_price, 2), v.descr
FROM (VALUES
    ('Phi quan ly toa A',   68.50, '68.5 m2 x 12,000 VND'),
    ('Phi ve sinh',          2.00, '2 cu dan'),
    ('Tien nuoc sinh hoat',  8.00, '8 m3 nuoc')
) AS v(fname, qty, descr)
JOIN fee_types ft ON ft.fee_name = v.fname;
-- Total = 822,000 + 60,000 + 120,000 = 1,002,000

-- 8c. A102 — ISSUED unpaid invoice (2026-12)
INSERT INTO invoices (apartment_id, invoice_number, billing_period, issue_date, due_date, total_amount, paid_amount, invoice_status, notes)
VALUES (
    (SELECT apartment_id FROM apartments WHERE apartment_code = 'A102'),
    'INV-202612-A102-01', DATE '2026-12-01', DATE '2026-12-01', DATE '2026-12-20',
    0.00, 0.00, 'ISSUED', 'Hoa don thang 12/2026 - chua thanh toan'
);

INSERT INTO invoice_details (invoice_id, fee_type_id, fee_name_snapshot, calculation_method_snapshot, quantity, unit_price, amount, description)
SELECT
    (SELECT invoice_id FROM invoices WHERE invoice_number = 'INV-202612-A102-01'),
    ft.fee_type_id, ft.fee_name, ft.calculation_method,
    v.qty, ft.unit_price, ROUND(v.qty * ft.unit_price, 2), v.descr
FROM (VALUES
    ('Phi quan ly toa A', 90.00, '90 m2 x 12,000 VND'),
    ('Phi ve sinh',        2.00, '2 dong so huu cu tru')
) AS v(fname, qty, descr)
JOIN fee_types ft ON ft.fee_name = v.fname;
-- Total = 1,080,000 + 60,000 = 1,140,000

-- 9. Online Payment Orders, Transactions & Webhook Events
-- 9a. Full payment SUCCEEDED for INV-202611-A101-01 (1,170,000)
INSERT INTO payment_orders (invoice_id, user_id, order_code, amount, payment_method, payment_status, idempotency_key)
VALUES (
    (SELECT invoice_id FROM invoices WHERE invoice_number = 'INV-202611-A101-01'),
    (SELECT user_id FROM users WHERE email = 'owner1@bluemoon.local'),
    'ORD-20261110-0001', 1170000.00, 'VNPAY', 'SUCCEEDED', 'idem-inv-202611-a101-01'
);

INSERT INTO payment_transactions (payment_order_id, provider_transaction_id, provider, amount, transaction_status, response_code, response_message, raw_response)
VALUES (
    (SELECT payment_order_id FROM payment_orders WHERE order_code = 'ORD-20261110-0001'),
    'VNP202611100001', 'VNPAY', 1170000.00, 'SUCCEEDED', '00', 'Transaction succeeded',
    '{"vnp_ResponseCode":"00","vnp_TransactionStatus":"00","vnp_TxnRef":"ORD-20261110-0001"}'::jsonb
);

UPDATE invoices
SET paid_amount = 1170000.00, invoice_status = 'PAID'
WHERE invoice_number = 'INV-202611-A101-01';

INSERT INTO payment_webhook_events (provider, provider_event_id, payment_order_id, event_type, processing_status, processed_at, payload)
VALUES (
    'VNPAY', 'VNP-IPN-20261110-0001',
    (SELECT payment_order_id FROM payment_orders WHERE order_code = 'ORD-20261110-0001'),
    'PAYMENT_SUCCEEDED', 'PROCESSED', CURRENT_TIMESTAMP,
    '{"vnp_TxnRef":"ORD-20261110-0001","vnp_TransactionNo":"VNP202611100001","vnp_ResponseCode":"00"}'::jsonb
);

-- Simulate duplicate webhook delivery safely ignored by ON CONFLICT
INSERT INTO payment_webhook_events (provider, provider_event_id, payment_order_id, event_type, processing_status, processed_at, payload)
VALUES (
    'VNPAY', 'VNP-IPN-20261110-0001',
    (SELECT payment_order_id FROM payment_orders WHERE order_code = 'ORD-20261110-0001'),
    'PAYMENT_SUCCEEDED', 'DUPLICATE', CURRENT_TIMESTAMP,
    '{"vnp_TxnRef":"ORD-20261110-0001","vnp_TransactionNo":"VNP202611100001","vnp_ResponseCode":"00"}'::jsonb
)
ON CONFLICT (provider, provider_event_id) DO NOTHING;

-- 9b. Partial payment SUCCEEDED (500,000) + FAILED attempt (502,000) for INV-202612-A201-01 (total 1,002,000)
INSERT INTO payment_orders (invoice_id, user_id, order_code, amount, payment_method, payment_status, idempotency_key)
VALUES
    (
        (SELECT invoice_id FROM invoices WHERE invoice_number = 'INV-202612-A201-01'),
        (SELECT user_id FROM users WHERE email = 'tenant1@bluemoon.local'),
        'ORD-20261205-0001', 500000.00, 'VNPAY', 'SUCCEEDED', 'idem-inv-202612-a201-p1'
    ),
    (
        (SELECT invoice_id FROM invoices WHERE invoice_number = 'INV-202612-A201-01'),
        (SELECT user_id FROM users WHERE email = 'tenant1@bluemoon.local'),
        'ORD-20261206-0002', 502000.00, 'VNPAY', 'FAILED', 'idem-inv-202612-a201-p2'
    );

INSERT INTO payment_transactions (payment_order_id, provider_transaction_id, provider, amount, transaction_status, response_code, response_message, raw_response)
VALUES
    (
        (SELECT payment_order_id FROM payment_orders WHERE order_code = 'ORD-20261205-0001'),
        'VNP202612050001', 'VNPAY', 500000.00, 'SUCCEEDED', '00', 'Partial payment succeeded',
        '{"vnp_ResponseCode":"00","vnp_TxnRef":"ORD-20261205-0001"}'::jsonb
    ),
    (
        (SELECT payment_order_id FROM payment_orders WHERE order_code = 'ORD-20261206-0002'),
        'VNP202612060002', 'VNPAY', 502000.00, 'FAILED', '51', 'Insufficient funds',
        '{"vnp_ResponseCode":"51","vnp_TxnRef":"ORD-20261206-0002"}'::jsonb
    );

UPDATE invoices
SET paid_amount = 500000.00, invoice_status = 'PARTIAL'
WHERE invoice_number = 'INV-202612-A201-01';

INSERT INTO payment_webhook_events (provider, provider_event_id, payment_order_id, event_type, processing_status, processed_at, payload)
VALUES
    (
        'VNPAY', 'VNP-IPN-20261205-0001',
        (SELECT payment_order_id FROM payment_orders WHERE order_code = 'ORD-20261205-0001'),
        'PAYMENT_SUCCEEDED', 'PROCESSED', CURRENT_TIMESTAMP,
        '{"vnp_TxnRef":"ORD-20261205-0001","vnp_ResponseCode":"00"}'::jsonb
    ),
    (
        'VNPAY', 'VNP-IPN-20261206-0002',
        (SELECT payment_order_id FROM payment_orders WHERE order_code = 'ORD-20261206-0002'),
        'PAYMENT_FAILED', 'PROCESSED', CURRENT_TIMESTAMP,
        '{"vnp_TxnRef":"ORD-20261206-0002","vnp_ResponseCode":"51"}'::jsonb
    );

COMMIT;
