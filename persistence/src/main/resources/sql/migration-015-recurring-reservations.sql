-- Migration 015: table for weekly recurring reservations.
-- Allows students to book a weekly recurring time slot with a tutor.
--
-- NOT run at application startup: migrations are not startup logic. Run
-- once, by hand, against an existing database:
--   psql -d paw -f migration-015-recurring-reservations.sql
-- Idempotent: uses IF NOT EXISTS so running it more than once changes nothing.

CREATE TABLE IF NOT EXISTS recurring_reservations (
    recurring_reservation_id BIGSERIAL PRIMARY KEY,
    tutor_id BIGINT NOT NULL REFERENCES users (user_id),
    student_id BIGINT NOT NULL REFERENCES users (user_id),
    language_code VARCHAR(8) NOT NULL,
    weekday SMALLINT NOT NULL CHECK (weekday BETWEEN 0 AND 6),
    time_start TIME NOT NULL,
    time_end TIME NOT NULL,
    first_class_date DATE NOT NULL,
    state VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    price NUMERIC(10,2) NOT NULL,
    currency VARCHAR(3) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    cancelled_at TIMESTAMPTZ,
    CHECK (state IN ('PENDING', 'CONFIRMED', 'CANCELLED')),
    CHECK (time_end > time_start),
    CHECK (price >= 0)
);

CREATE INDEX IF NOT EXISTS idx_recurring_reservations_tutor_id
    ON recurring_reservations (tutor_id);

CREATE INDEX IF NOT EXISTS idx_recurring_reservations_student_id
    ON recurring_reservations (student_id);

CREATE INDEX IF NOT EXISTS idx_recurring_reservations_tutor_weekday
    ON recurring_reservations (tutor_id, weekday);
