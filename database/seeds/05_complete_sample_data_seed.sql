-- Add realistic, relational sample records to every currently empty business table.
-- Safe to run repeatedly. Does not truncate or reset existing application data.
-- Target: local development database after Flyway migrations and account seed.

BEGIN;

-- Ownership history and active lease for the existing A101/A201 demo residents.
INSERT INTO apartment_ownerships (apartment_id, resident_id, ownership_share, valid_from)
SELECT a.apartment_id, r.resident_id, 100.00, DATE '2024-01-01'
FROM apartments a
JOIN buildings b ON b.building_id = a.building_id AND b.building_code = 'DEMO-01'
JOIN residents r ON r.email = 'resident.demo@bluemoon.vn'
WHERE a.apartment_code IN ('A101', 'A201')
  AND NOT EXISTS (
      SELECT 1 FROM apartment_ownerships x
      WHERE x.apartment_id = a.apartment_id AND x.resident_id = r.resident_id AND x.valid_to IS NULL
  );

INSERT INTO contracts (apartment_id, lessor_resident_id, tenant_resident_id, contract_number,
                       start_date, end_date, monthly_rent, deposit_amount, contract_status, notes)
SELECT a.apartment_id, owner.resident_id, tenant.resident_id, 'DEMO-LEASE-A201-2026',
       DATE '2026-01-01', DATE '2027-12-31', 12500000.00, 25000000.00, 'ACTIVE',
       'Hợp đồng mẫu thuê căn A201; hai bên và số tiền chỉ phục vụ môi trường demo.'
FROM apartments a
JOIN buildings b ON b.building_id = a.building_id AND b.building_code = 'DEMO-01'
JOIN residents owner ON owner.email = 'resident.demo@bluemoon.vn'
JOIN residents tenant ON tenant.email = 'resident2.demo@bluemoon.vn'
WHERE a.apartment_code = 'A201'
  AND NOT EXISTS (SELECT 1 FROM contracts c WHERE c.contract_number = 'DEMO-LEASE-A201-2026');

UPDATE apartment_residents ar
SET contract_id = c.contract_id
FROM contracts c
WHERE ar.apartment_id = c.apartment_id
  AND ar.resident_id = c.tenant_resident_id
  AND ar.resident_status = 'ACTIVE'
  AND ar.contract_id IS NULL
  AND c.contract_number = 'DEMO-LEASE-A201-2026';

-- A pending invoice payment with a sanitized gateway response and webhook event.
INSERT INTO payment_orders (invoice_id, user_id, order_code, amount, payment_method, payment_status, idempotency_key)
SELECT i.invoice_id, u.user_id, 'DEMO-PAY-202612-A101', i.total_amount - i.paid_amount,
       'VNPAY', 'PENDING', 'demo-pay-202612-a101'
FROM invoices i
JOIN apartments a ON a.apartment_id = i.apartment_id AND a.apartment_code = 'A101'
JOIN users u ON u.email = 'resident.demo@bluemoon.vn'
WHERE i.invoice_number = 'DEMO-INV-A101-202612'
  AND i.total_amount > i.paid_amount
  AND NOT EXISTS (SELECT 1 FROM payment_orders p WHERE p.order_code = 'DEMO-PAY-202612-A101');

INSERT INTO payment_transactions (payment_order_id, provider_transaction_id, provider, amount,
                                 transaction_status, response_code, response_message, raw_response)
SELECT p.payment_order_id, NULL, 'VNPAY', p.amount, 'PENDING', NULL,
       'Đang chờ cư dân hoàn tất thanh toán tại cổng sandbox.',
       '{"environment":"sandbox","state":"pending"}'::jsonb
FROM payment_orders p
WHERE p.order_code = 'DEMO-PAY-202612-A101'
  AND NOT EXISTS (
      SELECT 1 FROM payment_transactions t
      WHERE t.payment_order_id = p.payment_order_id AND t.transaction_status = 'PENDING'
  );

INSERT INTO payment_webhook_events (provider, provider_event_id, payment_order_id, event_type,
                                    processing_status, payload)
SELECT 'VNPAY', 'DEMO-EVT-202612-A101-PENDING', p.payment_order_id,
       'PAYMENT_PENDING', 'RECEIVED',
       '{"orderCode":"DEMO-PAY-202612-A101","state":"pending","environment":"sandbox"}'::jsonb
FROM payment_orders p
WHERE p.order_code = 'DEMO-PAY-202612-A101'
  AND NOT EXISTS (
      SELECT 1 FROM payment_webhook_events e
      WHERE e.provider = 'VNPAY' AND e.provider_event_id = 'DEMO-EVT-202612-A101-PENDING'
  );

-- Resident feedback and management response.
INSERT INTO resident_feedback (submitted_by_user_id, apartment_id, category, subject, content, status)
SELECT u.user_id, a.apartment_id, 'FACILITY',
       'Lịch vệ sinh phòng sinh hoạt cộng đồng',
       'Đề nghị bổ sung lịch vệ sinh sau các khung giờ đặt phòng đông cư dân.',
       'IN_REVIEW'
FROM users u
JOIN apartments a ON a.apartment_code = 'A101'
WHERE u.email = 'resident.demo@bluemoon.vn'
  AND NOT EXISTS (
      SELECT 1 FROM resident_feedback f
      WHERE f.submitted_by_user_id = u.user_id AND f.subject = 'Lịch vệ sinh phòng sinh hoạt cộng đồng'
  );

INSERT INTO feedback_responses (feedback_id, responded_by_user_id, response_content)
SELECT f.feedback_id, manager.user_id,
       'Ban quản lý đã tiếp nhận góp ý và đưa lịch vệ sinh bổ sung vào kế hoạch tuần tới.'
FROM resident_feedback f
JOIN users manager ON manager.email = 'manager.demo@bluemoon.vn'
WHERE f.subject = 'Lịch vệ sinh phòng sinh hoạt cộng đồng'
  AND NOT EXISTS (SELECT 1 FROM feedback_responses r WHERE r.feedback_id = f.feedback_id);

-- One open resident survey and one sample response.
INSERT INTO surveys (building_id, title, description, start_at, end_at, status, created_by_user_id)
SELECT b.building_id,
       'Khảo sát khung giờ sử dụng phòng sinh hoạt',
       'Chọn khung giờ phù hợp để Ban quản lý điều chỉnh lịch mở cửa trong quý tới.',
       CURRENT_TIMESTAMP - INTERVAL '1 day', CURRENT_TIMESTAMP + INTERVAL '14 days', 'OPEN', manager.user_id
FROM buildings b
JOIN users manager ON manager.email = 'manager.demo@bluemoon.vn'
WHERE b.building_code = 'DEMO-01'
  AND NOT EXISTS (
      SELECT 1 FROM surveys s
      WHERE s.building_id = b.building_id AND s.title = 'Khảo sát khung giờ sử dụng phòng sinh hoạt'
  );

INSERT INTO survey_responses (survey_id, submitted_by_user_id, answer_payload)
SELECT s.survey_id, resident.user_id,
       '{"preferredTime":"18:00-20:00","comment":"Khung giờ sau giờ làm phù hợp với gia đình."}'
FROM surveys s
JOIN buildings b ON b.building_id = s.building_id AND b.building_code = 'DEMO-01'
JOIN users resident ON resident.email = 'resident.demo@bluemoon.vn'
WHERE s.title = 'Khảo sát khung giờ sử dụng phòng sinh hoạt'
  AND NOT EXISTS (
      SELECT 1 FROM survey_responses r
      WHERE r.survey_id = s.survey_id AND r.submitted_by_user_id = resident.user_id
  );

-- Visitor registration with check-in and check-out history.
INSERT INTO visitors (full_name)
SELECT 'Nguyễn Hoàng Long'
WHERE NOT EXISTS (SELECT 1 FROM visitors v WHERE v.full_name = 'Nguyễn Hoàng Long');

INSERT INTO visitor_registrations (registration_code, visitor_id, apartment_id, registered_by_user_id,
                                   status, expected_arrival, expected_departure)
SELECT 'DEMO-VIS-202612-A101', v.visitor_id, a.apartment_id, u.user_id,
       'COMPLETED', CURRENT_TIMESTAMP - INTERVAL '3 days 14 hours',
       CURRENT_TIMESTAMP - INTERVAL '3 days 11 hours'
FROM visitors v
JOIN apartments a ON a.apartment_code = 'A101'
JOIN users u ON u.email = 'resident.demo@bluemoon.vn'
WHERE v.full_name = 'Nguyễn Hoàng Long'
  AND NOT EXISTS (
      SELECT 1 FROM visitor_registrations r WHERE r.registration_code = 'DEMO-VIS-202612-A101'
  );

INSERT INTO visitor_checkins (registration_id, event_type, recorded_by_user_id, occurred_at)
SELECT r.registration_id, e.event_type, manager.user_id, e.occurred_at
FROM visitor_registrations r
JOIN users manager ON manager.email = 'manager.demo@bluemoon.vn'
JOIN (VALUES
    ('CHECK_IN', CURRENT_TIMESTAMP - INTERVAL '3 days 14 hours'),
    ('CHECK_OUT', CURRENT_TIMESTAMP - INTERVAL '3 days 11 hours')
) AS e(event_type, occurred_at) ON TRUE
WHERE r.registration_code = 'DEMO-VIS-202612-A101'
  AND NOT EXISTS (
      SELECT 1 FROM visitor_checkins x
      WHERE x.registration_id = r.registration_id AND x.event_type = e.event_type
  );

-- Bring parcel event history in line with the existing READY_FOR_PICKUP parcel.
INSERT INTO parcel_events (parcel_id, event_type, actor_user_id, occurred_at)
SELECT p.parcel_id, e.event_type, staff.user_id, e.occurred_at
FROM parcels p
JOIN users staff ON staff.email = 'manager.demo@bluemoon.vn'
JOIN (VALUES
    ('RECEIVED', CURRENT_TIMESTAMP - INTERVAL '2 hours'),
    ('NOTIFIED', CURRENT_TIMESTAMP - INTERVAL '110 minutes'),
    ('READY_FOR_PICKUP', CURRENT_TIMESTAMP - INTERVAL '100 minutes')
) AS e(event_type, occurred_at) ON TRUE
WHERE p.tracking_code = 'DEMO-TRACK-001'
  AND NOT EXISTS (
      SELECT 1 FROM parcel_events x
      WHERE x.parcel_id = p.parcel_id AND x.event_type = e.event_type
  );

COMMIT;
