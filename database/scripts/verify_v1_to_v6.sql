-- =============================================================================
-- Script:  verify_v1_to_v6.sql
-- Project: BlueMoon Apartment Management System
-- Engine:  PostgreSQL 18
-- Purpose: Automated verification of V1-V6 schema, seed data, FK/UNIQUE/CHECK/
--          EXCLUSION constraints, invoice total calculation, atomic payment
--          update, and webhook deduplication.
-- =============================================================================

-- 1. Verify invoice totals synced from invoice_details
SELECT invoice_number, total_amount, paid_amount, invoice_status
FROM invoices
ORDER BY invoice_number;

-- 2. Verify non-resident owner scenario (Do Chu Nha Cho Thue owns A201 but has 0 rows in apartment_residents)
SELECT r.full_name,
       COUNT(DISTINCT ao.ownership_id) AS ownership_count,
       COUNT(DISTINCT ar.apartment_resident_id) AS residency_count
FROM residents r
LEFT JOIN apartment_ownerships ao ON ao.resident_id = r.resident_id
LEFT JOIN apartment_residents ar ON ar.resident_id = r.resident_id
WHERE r.full_name = 'Do Chu Nha Cho Thue'
GROUP BY r.full_name;

-- 3. Comprehensive constraint & business-rule tests
DO $$
DECLARE
    v_a101_id        BIGINT;
    v_a102_id        BIGINT;
    v_a201_id        BIGINT;
    v_owner1_id      BIGINT;
    v_landlord_id    BIGINT;
    v_tenant1_id     BIGINT;
    v_coowner_a_id   BIGINT;
    v_contract_id    BIGINT;
    v_inv_paid_id    BIGINT;
    v_inv_partial_id BIGINT;
    v_user_tenant_id BIGINT;
    v_order_succ_id  BIGINT;
    v_fee_mgmt_id    BIGINT;
    v_old_snapshot   NUMERIC(15, 2);
BEGIN
    SELECT apartment_id INTO v_a101_id FROM apartments WHERE apartment_code = 'A101';
    SELECT apartment_id INTO v_a102_id FROM apartments WHERE apartment_code = 'A102';
    SELECT apartment_id INTO v_a201_id FROM apartments WHERE apartment_code = 'A201';
    SELECT resident_id  INTO v_owner1_id FROM residents WHERE full_name = 'Le Chu So Huu 1';
    SELECT resident_id  INTO v_landlord_id FROM residents WHERE full_name = 'Do Chu Nha Cho Thue';
    SELECT resident_id  INTO v_tenant1_id FROM residents WHERE full_name = 'Pham Nguoi Thue';
    SELECT resident_id  INTO v_coowner_a_id FROM residents WHERE full_name = 'Hoang Dong So Huu A';
    SELECT contract_id  INTO v_contract_id FROM contracts WHERE contract_number = 'HD-A201-2026-01';
    SELECT invoice_id   INTO v_inv_paid_id FROM invoices WHERE invoice_number = 'INV-202611-A101-01';
    SELECT invoice_id   INTO v_inv_partial_id FROM invoices WHERE invoice_number = 'INV-202612-A201-01';
    SELECT user_id      INTO v_user_tenant_id FROM users WHERE email = 'tenant1@bluemoon.local';
    SELECT payment_order_id INTO v_order_succ_id FROM payment_orders WHERE order_code = 'ORD-20261110-0001';
    SELECT fee_type_id  INTO v_fee_mgmt_id FROM fee_types WHERE fee_name = 'Phi quan ly toa A';

    -- 3.1 Ownership total share > 100% rejected
    BEGIN
        INSERT INTO apartment_ownerships (apartment_id, resident_id, ownership_share, valid_from)
        VALUES (v_a102_id, v_owner1_id, 10.00, DATE '2025-01-01');
        RAISE EXCEPTION 'FAIL: total ownership_share > 100%% was allowed';
    EXCEPTION WHEN check_violation THEN
        RAISE NOTICE 'PASS: total ownership_share > 100%% rejected';
    END;

    -- 3.2 Overlapping ownership for same (apartment, resident) rejected
    BEGIN
        INSERT INTO apartment_ownerships (apartment_id, resident_id, ownership_share, valid_from)
        VALUES (v_a102_id, v_coowner_a_id, 5.00, DATE '2025-01-01');
        RAISE EXCEPTION 'FAIL: overlapping ownership for same resident was allowed';
    EXCEPTION WHEN exclusion_violation OR check_violation THEN
        RAISE NOTICE 'PASS: overlapping ownership for same resident rejected';
    END;

    -- 3.3 Deleting resident with ownership/contract/residency history blocked
    BEGIN
        DELETE FROM residents WHERE resident_id = v_landlord_id;
        RAISE EXCEPTION 'FAIL: deleting resident with history was allowed';
    EXCEPTION WHEN restrict_violation THEN
        RAISE NOTICE 'PASS: deleting resident with history blocked by RESTRICT';
    END;

    -- 3.4 Contract end_date < start_date rejected
    BEGIN
        INSERT INTO contracts (apartment_id, lessor_resident_id, tenant_resident_id, contract_number, start_date, end_date, monthly_rent)
        VALUES (v_a101_id, v_owner1_id, v_tenant1_id, 'HD-BAD-DATE', DATE '2026-12-01', DATE '2026-11-01', 10000000);
        RAISE EXCEPTION 'FAIL: contract with end_date < start_date was allowed';
    EXCEPTION WHEN check_violation THEN
        RAISE NOTICE 'PASS: contract end_date < start_date rejected';
    END;

    -- 3.5 Overlapping ACTIVE lease on A201 rejected
    BEGIN
        INSERT INTO contracts (apartment_id, lessor_resident_id, tenant_resident_id, contract_number, start_date, end_date, monthly_rent, contract_status)
        VALUES (v_a201_id, v_landlord_id, v_owner1_id, 'HD-A201-OVERLAP', DATE '2026-06-01', DATE '2027-06-01', 12000000, 'ACTIVE');
        RAISE EXCEPTION 'FAIL: overlapping ACTIVE lease was allowed';
    EXCEPTION WHEN exclusion_violation THEN
        RAISE NOTICE 'PASS: overlapping ACTIVE lease rejected';
    END;

    -- 3.6 Deleting contract referenced by apartment_residents blocked
    BEGIN
        DELETE FROM contracts WHERE contract_id = v_contract_id;
        RAISE EXCEPTION 'FAIL: deleting referenced contract was allowed';
    EXCEPTION WHEN restrict_violation THEN
        RAISE NOTICE 'PASS: deleting referenced contract blocked by RESTRICT';
    END;

    -- 3.7 Linking apartment_residents to contract of WRONG apartment rejected
    BEGIN
        INSERT INTO apartment_residents (apartment_id, resident_id, contract_id, relation_type, move_in_date, resident_status)
        VALUES (v_a101_id, v_tenant1_id, v_contract_id, 'TENANT', DATE '2028-01-01', 'ACTIVE');
        RAISE EXCEPTION 'FAIL: contract from wrong apartment was allowed';
    EXCEPTION WHEN check_violation THEN
        RAISE NOTICE 'PASS: contract from wrong apartment rejected';
    END;

    -- 3.8 Overlapping residency for same resident rejected
    BEGIN
        INSERT INTO apartment_residents (apartment_id, resident_id, contract_id, relation_type, move_in_date, resident_status)
        VALUES (v_a101_id, v_tenant1_id, NULL, 'FAMILY_MEMBER', DATE '2026-06-01', 'ACTIVE');
        RAISE EXCEPTION 'FAIL: overlapping residency for same resident was allowed';
    EXCEPTION WHEN exclusion_violation THEN
        RAISE NOTICE 'PASS: overlapping residency for same resident rejected';
    END;

    -- 3.9 Negative fee unit_price rejected
    BEGIN
        INSERT INTO fee_types (fee_name, calculation_method, unit_price, effective_from)
        VALUES ('Bad Fee', 'FIXED', -100.00, DATE '2026-01-01');
        RAISE EXCEPTION 'FAIL: negative fee unit_price was allowed';
    EXCEPTION WHEN check_violation THEN
        RAISE NOTICE 'PASS: negative fee unit_price rejected';
    END;

    -- 3.10 Updating fee_types unit_price does NOT alter issued invoice_details snapshot
    SELECT unit_price INTO v_old_snapshot
    FROM invoice_details
    WHERE invoice_id = v_inv_paid_id AND fee_type_id = v_fee_mgmt_id;

    UPDATE fee_types SET unit_price = 15000.00 WHERE fee_type_id = v_fee_mgmt_id;

    IF (SELECT unit_price FROM invoice_details WHERE invoice_id = v_inv_paid_id AND fee_type_id = v_fee_mgmt_id) <> v_old_snapshot THEN
        RAISE EXCEPTION 'FAIL: issued invoice snapshot changed after fee_types update';
    END IF;
    UPDATE fee_types SET unit_price = 12000.00 WHERE fee_type_id = v_fee_mgmt_id;
    RAISE NOTICE 'PASS: issued invoice snapshot immutable on fee_types price update';

    -- 3.11 Mutating invoice_details of PAID invoice rejected
    BEGIN
        INSERT INTO invoice_details (invoice_id, fee_type_id, fee_name_snapshot, calculation_method_snapshot, quantity, unit_price, amount)
        VALUES (v_inv_paid_id, v_fee_mgmt_id, 'Extra', 'FIXED', 1, 10000, 10000);
        RAISE EXCEPTION 'FAIL: modifying PAID invoice_details was allowed';
    EXCEPTION WHEN check_violation THEN
        RAISE NOTICE 'PASS: modifying PAID invoice_details rejected';
    END;

    -- 3.12 Overpaying invoice (paid_amount > total_amount) rejected
    BEGIN
        UPDATE invoices SET paid_amount = total_amount + 1000.00, invoice_status = 'PAID'
        WHERE invoice_id = v_inv_partial_id;
        RAISE EXCEPTION 'FAIL: overpayment was allowed';
    EXCEPTION WHEN check_violation THEN
        RAISE NOTICE 'PASS: invoice overpayment rejected';
    END;

    -- 3.13 Duplicate payment_orders.idempotency_key rejected
    BEGIN
        INSERT INTO payment_orders (invoice_id, user_id, order_code, amount, payment_method, idempotency_key)
        VALUES (v_inv_partial_id, v_user_tenant_id, 'ORD-DUP-IDEM', 502000.00, 'VNPAY', 'idem-inv-202612-a201-p1');
        RAISE EXCEPTION 'FAIL: duplicate idempotency_key was allowed';
    EXCEPTION WHEN unique_violation THEN
        RAISE NOTICE 'PASS: duplicate payment_orders.idempotency_key rejected';
    END;

    -- 3.14 Duplicate provider_transaction_id rejected
    BEGIN
        INSERT INTO payment_transactions (payment_order_id, provider_transaction_id, provider, amount, transaction_status)
        VALUES (v_order_succ_id, 'VNP202611100001', 'VNPAY', 1170000.00, 'FAILED');
        RAISE EXCEPTION 'FAIL: duplicate provider_transaction_id was allowed';
    EXCEPTION WHEN unique_violation THEN
        RAISE NOTICE 'PASS: duplicate provider_transaction_id rejected';
    END;

    -- 3.15 Second SUCCEEDED transaction on same payment_order rejected
    BEGIN
        INSERT INTO payment_transactions (payment_order_id, provider_transaction_id, provider, amount, transaction_status)
        VALUES (v_order_succ_id, 'VNP202611109999', 'VNPAY', 1170000.00, 'SUCCEEDED');
        RAISE EXCEPTION 'FAIL: second SUCCEEDED transaction on same order was allowed';
    EXCEPTION WHEN unique_violation THEN
        RAISE NOTICE 'PASS: second SUCCEEDED transaction on same order rejected';
    END;

    -- 3.16 Duplicate webhook (provider, provider_event_id) rejected
    BEGIN
        INSERT INTO payment_webhook_events (provider, provider_event_id, payment_order_id, event_type, payload)
        VALUES ('VNPAY', 'VNP-IPN-20261110-0001', v_order_succ_id, 'PAYMENT_SUCCEEDED', '{}'::jsonb);
        RAISE EXCEPTION 'FAIL: duplicate webhook event was allowed';
    EXCEPTION WHEN unique_violation THEN
        RAISE NOTICE 'PASS: duplicate webhook event rejected';
    END;
END;
$$;

-- 4. Atomic payment completion transaction test for remaining balance of INV-202612-A201-01 (502,000)
BEGIN;
    INSERT INTO payment_orders (invoice_id, user_id, order_code, amount, payment_method, payment_status, idempotency_key)
    VALUES (
        (SELECT invoice_id FROM invoices WHERE invoice_number = 'INV-202612-A201-01'),
        (SELECT user_id FROM users WHERE email = 'tenant1@bluemoon.local'),
        'ORD-20261207-0003', 502000.00, 'VNPAY', 'SUCCEEDED', 'idem-inv-202612-a201-p3'
    );

    INSERT INTO payment_transactions (payment_order_id, provider_transaction_id, provider, amount, transaction_status, response_code, response_message)
    VALUES (
        (SELECT payment_order_id FROM payment_orders WHERE order_code = 'ORD-20261207-0003'),
        'VNP202612070003', 'VNPAY', 502000.00, 'SUCCEEDED', '00', 'Remaining balance paid'
    );

    UPDATE invoices
    SET paid_amount = paid_amount + 502000.00,
        invoice_status = CASE WHEN paid_amount + 502000.00 = total_amount THEN 'PAID' ELSE 'PARTIAL' END
    WHERE invoice_number = 'INV-202612-A201-01';
COMMIT;

SELECT invoice_number, total_amount, paid_amount, invoice_status
FROM invoices
WHERE invoice_number = 'INV-202612-A201-01';

-- 5. Count all public tables (expect 16 tables across V1-V6)
SELECT COUNT(*) AS total_tables
FROM information_schema.tables
WHERE table_schema = 'public' AND table_type = 'BASE TABLE';
