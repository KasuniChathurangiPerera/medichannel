-- Migration: rename PATIENT role to CUSTOMER and ensure doctors.full_name_hmac exists.
-- Safe to run multiple times against an existing medichannel PostgreSQL database.
BEGIN;

DO $$
DECLARE
    constraint_rec RECORD;
BEGIN
    FOR constraint_rec IN
        SELECT conname
        FROM pg_constraint
        WHERE conrelid = 'users'::regclass
          AND contype = 'c'
          AND pg_get_constraintdef(oid) ILIKE '%role%'
    LOOP
        EXECUTE format('ALTER TABLE users DROP CONSTRAINT %I', constraint_rec.conname);
    END LOOP;
END $$;

UPDATE users
SET role = 'CUSTOMER'
WHERE role = 'PATIENT';

ALTER TABLE users
    ADD CONSTRAINT users_role_check
    CHECK (role IN ('CUSTOMER', 'DOCTOR', 'MANAGER', 'ADMIN'));

ALTER TABLE doctors
    ADD COLUMN IF NOT EXISTS full_name_hmac CHAR(64);

COMMIT;
