
-- MediChannel PostgreSQL schema. Execute with database selected as medichannel.
CREATE EXTENSION IF NOT EXISTS pgcrypto;

CREATE TABLE users (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  role VARCHAR(20) NOT NULL CHECK (role IN ('CUSTOMER','DOCTOR','MANAGER','ADMIN')),
  email_ciphertext TEXT NOT NULL,
  email_hmac CHAR(64) NOT NULL UNIQUE,
  password_hash VARCHAR(100) NOT NULL,
  account_status VARCHAR(15) NOT NULL DEFAULT 'ACTIVE' CHECK (account_status IN ('ACTIVE','INACTIVE','LOCKED')),
  failed_login_attempts SMALLINT NOT NULL DEFAULT 0 CHECK (failed_login_attempts BETWEEN 0 AND 5),
  locked_until TIMESTAMPTZ,
  must_change_password BOOLEAN NOT NULL DEFAULT FALSE,
  created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE patients (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  user_id UUID NOT NULL UNIQUE REFERENCES users(id),
  full_name_ciphertext TEXT NOT NULL,
  nic_ciphertext TEXT NOT NULL,
  nic_hmac CHAR(64) NOT NULL UNIQUE,
  date_of_birth_ciphertext TEXT NOT NULL,
  gender VARCHAR(20) NOT NULL CHECK (gender IN ('MALE','FEMALE','OTHER','PREFER_NOT_TO_SAY')),
  phone_ciphertext TEXT NOT NULL,
  address_ciphertext TEXT NOT NULL
);

CREATE TABLE specialisations (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  name VARCHAR(100) NOT NULL UNIQUE,
  description TEXT,
  active BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE doctors (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  user_id UUID NOT NULL UNIQUE REFERENCES users(id),
  full_name_ciphertext TEXT NOT NULL,
  full_name_hmac CHAR(64),
  slmc_registration_no VARCHAR(40) NOT NULL UNIQUE,
  specialisation_id UUID NOT NULL REFERENCES specialisations(id),
  qualifications TEXT NOT NULL,
  bio TEXT,
  default_fee NUMERIC(12,2) NOT NULL CHECK (default_fee >= 0),
  active BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE rooms (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  room_name VARCHAR(60) NOT NULL UNIQUE,
  location_note VARCHAR(150),
  active BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE sessions (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  doctor_id UUID NOT NULL REFERENCES doctors(id),
  session_date DATE NOT NULL,
  start_time TIME NOT NULL,
  end_time TIME NOT NULL,
  session_type VARCHAR(10) NOT NULL CHECK (session_type IN ('PHYSICAL','ONLINE')),
  room_id UUID REFERENCES rooms(id),
  max_patients SMALLINT NOT NULL CHECK (max_patients BETWEEN 1 AND 60),
  minutes_per_patient SMALLINT NOT NULL CHECK (minutes_per_patient BETWEEN 5 AND 30),
  fee_lkr NUMERIC(12,2) NOT NULL CHECK (fee_lkr >= 0),
  delay_minutes INTEGER NOT NULL DEFAULT 0 CHECK (delay_minutes >= 0),
  status VARCHAR(20) NOT NULL DEFAULT 'SCHEDULED'
    CHECK (status IN ('SCHEDULED','OPEN','IN_PROGRESS','COMPLETED','CANCELLED')),
  now_serving_number SMALLINT NOT NULL DEFAULT 0 CHECK (now_serving_number >= 0),
  created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  CHECK (end_time > start_time),
  CHECK ((session_type = 'PHYSICAL' AND room_id IS NOT NULL) OR (session_type = 'ONLINE' AND room_id IS NULL))
);

CREATE TABLE appointments (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  session_id UUID NOT NULL REFERENCES sessions(id),
  patient_id UUID NOT NULL REFERENCES patients(id),
  appointment_number SMALLINT NOT NULL CHECK (appointment_number >= 1),
  booking_reference VARCHAR(24) NOT NULL UNIQUE,
  reason_ciphertext TEXT NOT NULL,
  appointment_status VARCHAR(20) NOT NULL DEFAULT 'BOOKED'
    CHECK (appointment_status IN ('BOOKED','ARRIVED','IN_CONSULTATION','COMPLETED','NO_SHOW','CANCELLED')),
  payment_status VARCHAR(12) NOT NULL DEFAULT 'PENDING' CHECK (payment_status IN ('PENDING','PAID')),
  payment_method VARCHAR(10) CHECK (payment_method IN ('CASH','CARD')),
  checked_in_at TIMESTAMPTZ,
  booked_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  cancelled_at TIMESTAMPTZ,
  UNIQUE(session_id, appointment_number)
);
CREATE UNIQUE INDEX uq_active_patient_session ON appointments(session_id, patient_id)
  WHERE appointment_status <> 'CANCELLED';
CREATE INDEX idx_appointments_patient_status ON appointments(patient_id, appointment_status);
CREATE INDEX idx_sessions_date_status ON sessions(session_date, status);
CREATE INDEX idx_sessions_doctor_date ON sessions(doctor_id, session_date);

CREATE TABLE consultations (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  appointment_id UUID NOT NULL UNIQUE REFERENCES appointments(id),
  diagnosis_ciphertext TEXT,
  advice_ciphertext TEXT,
  prescription_ciphertext TEXT,
  started_at TIMESTAMPTZ,
  ended_at TIMESTAMPTZ,
  created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE chat_messages (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  consultation_id UUID NOT NULL REFERENCES consultations(id),
  sender_user_id UUID NOT NULL REFERENCES users(id),
  message_ciphertext TEXT NOT NULL,
  sent_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  CHECK (length(message_ciphertext) <= 5000)
);
CREATE INDEX idx_chat_consultation_time ON chat_messages(consultation_id, sent_at);

CREATE TABLE notifications (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  user_id UUID NOT NULL REFERENCES users(id),
  notification_type VARCHAR(30) NOT NULL CHECK (notification_type IN
    ('THREE_AWAY','CALLED','DELAYED','SESSION_CANCELLED','CONSULTATION_STARTED','GENERAL')),
  title VARCHAR(120) NOT NULL,
  body TEXT NOT NULL,
  read_at TIMESTAMPTZ,
  created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_notifications_user_unread ON notifications(user_id, created_at) WHERE read_at IS NULL;

CREATE TABLE feedback (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  appointment_id UUID NOT NULL UNIQUE REFERENCES appointments(id),
  patient_id UUID NOT NULL REFERENCES patients(id),
  rating SMALLINT NOT NULL CHECK (rating BETWEEN 1 AND 5),
  comment TEXT,
  moderation_status VARCHAR(12) NOT NULL DEFAULT 'PENDING' CHECK (moderation_status IN ('PENDING','APPROVED','HIDDEN')),
  created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE notices (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  title VARCHAR(160) NOT NULL,
  body TEXT NOT NULL,
  published BOOLEAN NOT NULL DEFAULT FALSE,
  published_at TIMESTAMPTZ,
  created_by UUID NOT NULL REFERENCES users(id),
  created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE audit_logs (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  actor_user_id UUID REFERENCES users(id),
  action VARCHAR(60) NOT NULL,
  target_type VARCHAR(40) NOT NULL,
  target_id UUID,
  ip_address INET,
  occurred_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_audit_actor_time ON audit_logs(actor_user_id, occurred_at DESC);

-- Audit rows are append-only for the application role; enforce with a trigger.
CREATE OR REPLACE FUNCTION prevent_audit_mutation() RETURNS trigger AS $$
BEGIN
  RAISE EXCEPTION 'Audit records are append-only';
END;
$$ LANGUAGE plpgsql;
CREATE TRIGGER audit_no_update_delete
BEFORE UPDATE OR DELETE ON audit_logs
FOR EACH ROW EXECUTE FUNCTION prevent_audit_mutation();
