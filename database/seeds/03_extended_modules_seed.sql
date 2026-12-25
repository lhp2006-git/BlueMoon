-- BlueMoon realistic sample data for modules added in V7-V11.
-- Run after database/seed/dev_seed.sql on a development database only.
-- Idempotent by business keys; does not delete or reset existing records.

BEGIN;

-- Vehicles and parking: residents in A101/B101, with an approved manager.
INSERT INTO vehicles (resident_id, vehicle_type, license_plate, brand_model, status)
SELECT r.resident_id, v.vehicle_type, v.license_plate, v.brand_model, v.status
FROM (VALUES
    ('resident@bluemoon.vn', 'MOTORBIKE', '29B1-638.42', 'Honda Vision 2023', 'ACTIVE'),
    ('cu.dan.b101@bluemoon.vn', 'CAR', '30K-218.76', 'Toyota Corolla Cross 2024', 'ACTIVE'),
    ('cu.dan.a201@bluemoon.vn', 'ELECTRIC_BIKE', '29MĐ1-051.38', 'VinFast Evo200', 'PENDING')
) AS v(email, vehicle_type, license_plate, brand_model, status)
JOIN residents r ON r.email = v.email
WHERE NOT EXISTS (SELECT 1 FROM vehicles x WHERE x.license_plate = v.license_plate);

INSERT INTO parking_slots (building_id, slot_code, floor_or_zone, vehicle_type_supported, status)
SELECT b.building_id, s.slot_code, s.zone, s.vehicle_type, s.status
FROM (VALUES
    ('BM-A', 'A-CAR-018', 'B1 - Khu ô tô', 'CAR', 'AVAILABLE'),
    ('BM-A', 'A-MOTO-042', 'B1 - Khu xe máy', 'MOTORBIKE', 'AVAILABLE'),
    ('BM-B', 'B-CAR-011', 'B2 - Khu ô tô', 'CAR', 'AVAILABLE'),
    ('BM-B', 'B-BIKE-006', 'B2 - Khu xe đạp điện', 'ELECTRIC_BIKE', 'AVAILABLE')
) AS s(building_code, slot_code, zone, vehicle_type, status)
JOIN buildings b ON b.building_code = s.building_code
WHERE NOT EXISTS (
    SELECT 1 FROM parking_slots x WHERE x.building_id = b.building_id AND x.slot_code = s.slot_code
);

INSERT INTO parking_assignments (vehicle_id, parking_slot_id, valid_from, status, approved_by_user_id)
SELECT v.vehicle_id, p.parking_slot_id, CURRENT_DATE - INTERVAL '45 days', 'ACTIVE', u.user_id
FROM vehicles v
JOIN parking_slots p ON p.slot_code = CASE v.license_plate
    WHEN '29B1-638.42' THEN 'A-MOTO-042'
    WHEN '30K-218.76' THEN 'B-CAR-011'
END
JOIN users u ON u.email = 'manager.a@bluemoon.vn'
WHERE v.license_plate IN ('29B1-638.42', '30K-218.76')
  AND NOT EXISTS (SELECT 1 FROM parking_assignments x WHERE x.vehicle_id = v.vehicle_id AND x.status = 'ACTIVE');

-- Facilities and reservations.
INSERT INTO facilities (building_id, name, description, location, capacity, booking_required, status)
SELECT b.building_id, f.name, f.description, f.location, f.capacity, TRUE, 'ACTIVE'
FROM (VALUES
    ('BM-A', 'Phòng sinh hoạt cộng đồng', 'Không gian tổ chức họp cư dân và sinh hoạt gia đình.', 'Tầng 2, tháp A', 40),
    ('BM-A', 'Sân cầu lông', 'Sân trong nhà, vui lòng mang giày thể thao phù hợp.', 'Tầng 3, tháp A', 8),
    ('BM-B', 'Phòng gym', 'Phòng tập cư dân với thiết bị cardio và tạ cơ bản.', 'Tầng 1, tháp B', 20)
) AS f(building_code, name, description, location, capacity)
JOIN buildings b ON b.building_code = f.building_code
WHERE NOT EXISTS (SELECT 1 FROM facilities x WHERE x.building_id = b.building_id AND x.name = f.name);

INSERT INTO facility_bookings (facility_id, apartment_id, booked_by_user_id, start_time, end_time,
                               attendee_count, status, purpose, approved_by_user_id, approved_at)
SELECT f.facility_id, a.apartment_id, resident.user_id,
       date_trunc('day', CURRENT_TIMESTAMP) + INTERVAL '3 days 18 hours',
       date_trunc('day', CURRENT_TIMESTAMP) + INTERVAL '3 days 20 hours',
       6, 'APPROVED', 'Sinh hoạt gia đình cuối tuần', manager.user_id, CURRENT_TIMESTAMP
FROM facilities f
JOIN buildings b ON b.building_id = f.building_id AND b.building_code = 'BM-A'
JOIN apartments a ON a.building_id = b.building_id AND a.apartment_code = 'A101'
JOIN users resident ON resident.email = 'resident@bluemoon.vn'
JOIN users manager ON manager.email = 'manager.a@bluemoon.vn'
WHERE f.name = 'Phòng sinh hoạt cộng đồng'
  AND NOT EXISTS (SELECT 1 FROM facility_bookings x WHERE x.facility_id = f.facility_id AND x.purpose = 'Sinh hoạt gia đình cuối tuần');

-- Feedback and resident surveys.
INSERT INTO resident_feedback (submitted_by_user_id, apartment_id, category, subject, content, status)
SELECT u.user_id, a.apartment_id, d.category, d.subject, d.content, d.status
FROM (VALUES
    ('resident@bluemoon.vn', 'A101', 'FACILITY', 'Đề nghị bổ sung lịch vệ sinh sân chơi',
     'Khu vui chơi trẻ em thường đông vào cuối tuần. Ban quản lý có thể tăng tần suất vệ sinh vào chiều thứ Bảy không?', 'IN_REVIEW'),
    ('cu.dan.a201@bluemoon.vn', 'A201', 'SERVICE_QUALITY', 'Đèn hành lang tầng 2 chập chờn',
     'Đèn gần căn A201 chập chờn vào buổi tối, mong bộ phận kỹ thuật kiểm tra và thay bóng nếu cần.', 'OPEN'),
    ('cu.dan.b101@bluemoon.vn', 'B101', 'CLEANLINESS', 'Góp ý khu vực sảnh thang máy',
     'Đề nghị bố trí thêm thùng rác phân loại cạnh sảnh thang máy tầng 1.', 'RESOLVED')
) AS d(email, apartment_code, category, subject, content, status)
JOIN users u ON u.email = d.email
JOIN residents r ON r.user_id = u.user_id
JOIN apartment_residents ar ON ar.resident_id = r.resident_id AND ar.resident_status = 'ACTIVE'
JOIN apartments a ON a.apartment_id = ar.apartment_id AND a.apartment_code = d.apartment_code
WHERE NOT EXISTS (SELECT 1 FROM resident_feedback x WHERE x.subject = d.subject AND x.submitted_by_user_id = u.user_id);

INSERT INTO feedback_responses (feedback_id, responded_by_user_id, response_content)
SELECT f.feedback_id, u.user_id,
       CASE f.status
         WHEN 'RESOLVED' THEN 'Ban quản lý đã bổ sung thùng rác phân loại tại sảnh tầng 1. Cảm ơn cư dân đã góp ý.'
         ELSE 'Ban quản lý đã tiếp nhận phản ánh và chuyển bộ phận kỹ thuật kiểm tra trong ngày làm việc gần nhất.'
       END
FROM resident_feedback f
JOIN users u ON u.email = 'manager.a@bluemoon.vn'
WHERE f.subject IN ('Đèn hành lang tầng 2 chập chờn', 'Góp ý khu vực sảnh thang máy')
  AND NOT EXISTS (SELECT 1 FROM feedback_responses x WHERE x.feedback_id = f.feedback_id);

INSERT INTO surveys (building_id, title, description, start_at, end_at, status, created_by_user_id)
SELECT b.building_id, 'Khảo sát giờ hoạt động phòng gym',
       'Xin cư dân chọn khung giờ mở cửa phù hợp cho phòng gym trong quý tới.',
       CURRENT_TIMESTAMP - INTERVAL '2 days', CURRENT_TIMESTAMP + INTERVAL '12 days', 'OPEN', u.user_id
FROM buildings b
JOIN users u ON u.email = 'manager.a@bluemoon.vn'
WHERE b.building_code = 'BM-B'
  AND NOT EXISTS (SELECT 1 FROM surveys x WHERE x.title = 'Khảo sát giờ hoạt động phòng gym' AND x.building_id = b.building_id);

INSERT INTO survey_responses (survey_id, submitted_by_user_id, answer_payload)
SELECT s.survey_id, u.user_id, '{"preferredHours":"06:00-22:00","comment":"Khung giờ hiện tại phù hợp"}'
FROM surveys s
JOIN buildings b ON b.building_id = s.building_id AND b.building_code = 'BM-B'
JOIN users u ON u.email = 'cu.dan.b101@bluemoon.vn'
WHERE s.title = 'Khảo sát giờ hoạt động phòng gym'
  AND NOT EXISTS (SELECT 1 FROM survey_responses x WHERE x.survey_id = s.survey_id AND x.submitted_by_user_id = u.user_id);

-- Visitor registration and entry/exit history.
INSERT INTO visitors (full_name)
SELECT v.full_name FROM (VALUES ('Nguyễn Hoàng Long'), ('Trần Mỹ Linh')) AS v(full_name)
WHERE NOT EXISTS (SELECT 1 FROM visitors x WHERE x.full_name = v.full_name);

INSERT INTO visitor_registrations (registration_code, visitor_id, apartment_id, registered_by_user_id,
                                   status, expected_arrival, expected_departure)
SELECT d.code, v.visitor_id, a.apartment_id, u.user_id, d.status,
       date_trunc('day', CURRENT_TIMESTAMP) + INTERVAL '1 day 14 hours',
       date_trunc('day', CURRENT_TIMESTAMP) + INTERVAL '1 day 17 hours'
FROM (VALUES
    ('VIS-DEMO-2026-001', 'Nguyễn Hoàng Long', 'A101', 'resident@bluemoon.vn', 'APPROVED'),
    ('VIS-DEMO-2026-002', 'Trần Mỹ Linh', 'B101', 'cu.dan.b101@bluemoon.vn', 'PENDING')
) AS d(code, visitor_name, apartment_code, email, status)
JOIN visitors v ON v.full_name = d.visitor_name
JOIN apartments a ON a.apartment_code = d.apartment_code
JOIN users u ON u.email = d.email
WHERE NOT EXISTS (SELECT 1 FROM visitor_registrations x WHERE x.registration_code = d.code);

INSERT INTO visitor_checkins (registration_id, event_type, recorded_by_user_id, occurred_at)
SELECT vr.registration_id, 'CHECK_IN', u.user_id, CURRENT_TIMESTAMP - INTERVAL '1 hour'
FROM visitor_registrations vr
JOIN users u ON u.email = 'manager.a@bluemoon.vn'
WHERE vr.registration_code = 'VIS-DEMO-2026-001'
  AND NOT EXISTS (SELECT 1 FROM visitor_checkins x WHERE x.registration_id = vr.registration_id AND x.event_type = 'CHECK_IN');

-- Parcel intake, resident notification, pickup and exception records.
INSERT INTO parcels (apartment_id, recipient_resident_id, carrier, tracking_code, status, received_at, received_by,
                     handed_over_at, handed_over_by)
SELECT a.apartment_id, r.resident_id, d.carrier, d.tracking_code, d.status,
       CURRENT_TIMESTAMP - INTERVAL '2 days', staff.user_id,
       CASE WHEN d.status = 'HANDED_OVER' THEN CURRENT_TIMESTAMP - INTERVAL '1 day' ELSE NULL END,
       CASE WHEN d.status = 'HANDED_OVER' THEN staff.user_id ELSE NULL END
FROM (VALUES
    ('A101', 'resident@bluemoon.vn', 'GHN', 'GHN-BM-260001', 'HANDED_OVER'),
    ('A201', 'cu.dan.a201@bluemoon.vn', 'Viettel Post', 'VTP-BM-260002', 'READY_FOR_PICKUP'),
    ('B101', 'cu.dan.b101@bluemoon.vn', 'GHTK', 'GHTK-BM-260003', 'RECEIVED')
) AS d(apartment_code, email, carrier, tracking_code, status)
JOIN apartments a ON a.apartment_code = d.apartment_code
JOIN users u ON u.email = d.email
JOIN residents r ON r.user_id = u.user_id
JOIN users staff ON staff.email = 'manager.a@bluemoon.vn'
WHERE NOT EXISTS (SELECT 1 FROM parcels x WHERE x.carrier = d.carrier AND x.tracking_code = d.tracking_code);

INSERT INTO parcel_events (parcel_id, event_type, actor_user_id, occurred_at, reason_code)
SELECT p.parcel_id, e.event_type, u.user_id,
       CASE e.event_type WHEN 'RECEIVED' THEN p.received_at ELSE COALESCE(p.handed_over_at, p.received_at + INTERVAL '1 hour') END,
       NULL
FROM parcels p
JOIN (VALUES
    ('GHN-BM-260001', 'RECEIVED'), ('GHN-BM-260001', 'NOTIFIED'), ('GHN-BM-260001', 'HANDED_OVER'),
    ('VTP-BM-260002', 'RECEIVED'), ('VTP-BM-260002', 'NOTIFIED'), ('VTP-BM-260002', 'READY_FOR_PICKUP'),
    ('GHTK-BM-260003', 'RECEIVED')
) AS e(tracking_code, event_type) ON e.tracking_code = p.tracking_code
JOIN users u ON u.email = 'manager.a@bluemoon.vn'
WHERE NOT EXISTS (SELECT 1 FROM parcel_events x WHERE x.parcel_id = p.parcel_id AND x.event_type = e.event_type);

COMMIT;
