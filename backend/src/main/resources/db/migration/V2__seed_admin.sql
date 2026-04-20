-- Seed a default admin account.
-- Password: admin1234  (bcrypt, cost 10)
-- CHANGE THIS in production, or replace via a new migration after first login.
INSERT INTO admin_user (email, password_hash, name, role)
VALUES (
    'admin@issuemap.local',
    '$2a$12$1gOfRFOUXno7yjShR5FUA..0qk/JpPwx4Ive146UTZtH4hR22gWGy',
    'Default Admin',
    'ADMIN'
)
ON CONFLICT (email) DO NOTHING;
