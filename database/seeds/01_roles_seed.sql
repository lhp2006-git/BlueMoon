-- =============================================================================
-- Seed:    01_roles_seed.sql
-- Project: BlueMoon Apartment Management System
-- Engine:  PostgreSQL 18
-- Purpose: Idempotent seed data for core RBAC roles (ADMIN, MANAGER, ACCOUNTANT, RESIDENT)
-- =============================================================================

INSERT INTO roles (role_code, role_name, description)
VALUES
    ('ADMIN', 'System Administrator', 'Quản trị hệ thống: quản lý tài khoản, phân quyền, cấu hình và kiểm toán toàn hệ thống.'),
    ('MANAGER', 'Building Manager', 'Ban quản lý chung cư: quản lý căn hộ, cư dân, hợp đồng, thông báo và xử lý yêu cầu vận hành.'),
    ('ACCOUNTANT', 'Accountant', 'Kế toán: quản lý biểu phí, chỉ số điện nước, phát hành hóa đơn và đối soát thanh toán.'),
    ('RESIDENT', 'Resident', 'Cư dân: tra cứu thông tin căn hộ, xem thông báo, theo dõi hóa đơn và thanh toán trực tuyến.')
ON CONFLICT (role_code) DO UPDATE
SET
    role_name   = EXCLUDED.role_name,
    description = EXCLUDED.description;
