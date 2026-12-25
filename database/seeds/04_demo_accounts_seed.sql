-- Demo login accounts for local development only. Safe to run repeatedly.
-- Passwords: Manager@123 and Resident@123.
BEGIN;

INSERT INTO users (email, password_hash, full_name, phone, status)
VALUES
    ('manager.demo@bluemoon.vn', '$2a$10$M9poQyxdTF5KqYt43Nh6MecdAc2j42qE15uN5fJD8f6kwvrohxgim', 'Nguyễn Quản Lý Demo', '0901000091', 'ACTIVE'),
    ('resident.demo@bluemoon.vn', '$2a$10$uIWpwrD8GwjAIni0h1On4Ot7V.9J7Krpr8qsd12pXz2Wu7hgM1Xze', 'Nguyễn Cư Dân Demo', '0912000091', 'ACTIVE')
ON CONFLICT (email) DO UPDATE SET
    password_hash = EXCLUDED.password_hash,
    full_name = EXCLUDED.full_name,
    phone = EXCLUDED.phone,
    status = 'ACTIVE';

INSERT INTO user_roles (user_id, role_id)
SELECT u.user_id, r.role_id
FROM (VALUES
    ('manager.demo@bluemoon.vn', 'MANAGER'),
    ('resident.demo@bluemoon.vn', 'RESIDENT')
) AS demo(email, role_code)
JOIN users u ON u.email = demo.email
JOIN roles r ON r.role_code = demo.role_code
ON CONFLICT (user_id, role_id) DO NOTHING;

INSERT INTO residents (user_id, full_name, phone, email, date_of_birth, status)
SELECT u.user_id, u.full_name, u.phone, u.email, DATE '1995-04-12', 'ACTIVE'
FROM users u
WHERE u.email = 'resident.demo@bluemoon.vn'
  AND NOT EXISTS (SELECT 1 FROM residents r WHERE r.user_id = u.user_id);

INSERT INTO building_user_roles (building_id, user_id, role_id)
SELECT b.building_id, u.user_id, r.role_id
FROM buildings b
JOIN users u ON u.email = 'manager.demo@bluemoon.vn'
JOIN roles r ON r.role_code = 'MANAGER'
WHERE b.status = 'ACTIVE'
  AND NOT EXISTS (
      SELECT 1 FROM building_user_roles x
      WHERE x.building_id = b.building_id AND x.user_id = u.user_id AND x.role_id = r.role_id
  );

COMMIT;
