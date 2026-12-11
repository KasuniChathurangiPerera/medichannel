
-- Fictional demo reference data only. No usable login passwords are seeded.
INSERT INTO specialisations(name, description) VALUES
('Cardiology','Heart and circulation'),('Dermatology','Skin and hair'),('Paediatrics','Child health')
ON CONFLICT(name) DO NOTHING;

INSERT INTO rooms(room_name, location_note) VALUES
('Room 01','Ground floor'),('Room 02','Ground floor'),('Room 04','First floor')
ON CONFLICT(room_name) DO NOTHING;

-- Demo users intentionally have non-authentic placeholder hashes. Replace via a BCrypt seeder.
INSERT INTO users(id, role, email_ciphertext, email_hmac, password_hash) VALUES
('10000000-0000-0000-0000-000000000001','ADMIN','SEED_CIPHERTEXT_ADMIN',repeat('a',64),'{bcrypt}$2a$12$PLACEHOLDER_NOT_A_LOGIN_HASH'),
('10000000-0000-0000-0000-000000000002','MANAGER','SEED_CIPHERTEXT_MANAGER',repeat('b',64),'{bcrypt}$2a$12$PLACEHOLDER_NOT_A_LOGIN_HASH'),
('10000000-0000-0000-0000-000000000003','DOCTOR','SEED_CIPHERTEXT_DOCTOR',repeat('c',64),'{bcrypt}$2a$12$PLACEHOLDER_NOT_A_LOGIN_HASH'),
('10000000-0000-0000-0000-000000000004','CUSTOMER','SEED_CIPHERTEXT_CUSTOMER',repeat('d',64),'{bcrypt}$2a$12$PLACEHOLDER_NOT_A_LOGIN_HASH')
ON CONFLICT DO NOTHING;

-- For a real demo, insert encrypted patient/doctor profiles using the backend encryption service.
