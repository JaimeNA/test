-- Migration 003: rename the reservations.state values from Spanish to English
-- ('pendiente'->'PENDING', 'confirmada'->'CONFIRMED', 'cancelada'->'CANCELLED')
-- so the state contract between the DB, the DAO and the service is one language.
--
-- NOT run at application startup: migrations are not startup logic. Run once,
-- by hand, against an existing database:
--   psql -d paw2026b02 -f migration-003-reservation-state-english.sql
-- Idempotent and non-destructive: it only rewrites known values and adds a
-- CHECK constraint. On an empty database it is not needed: schema.sql already
-- creates the column with the English default and the CHECK.

ALTER TABLE reservations ALTER COLUMN state DROP DEFAULT;

UPDATE reservations SET state = 'PENDING'   WHERE state = 'pendiente';
UPDATE reservations SET state = 'CONFIRMED' WHERE state = 'confirmada';
UPDATE reservations SET state = 'CANCELLED' WHERE state = 'cancelada';

ALTER TABLE reservations ALTER COLUMN state SET DEFAULT 'PENDING';

ALTER TABLE reservations DROP CONSTRAINT IF EXISTS reservations_state_check;
ALTER TABLE reservations ADD CONSTRAINT reservations_state_check
    CHECK (state IN ('PENDING', 'CONFIRMED', 'CANCELLED'));
