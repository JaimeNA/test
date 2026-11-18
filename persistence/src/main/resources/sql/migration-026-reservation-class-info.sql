-- Migration 026: add class_info to reservations and recurring_reservations.
-- Stores the tutor-editable details for a class (meeting link, physical address,
-- or instructions), bounded to 200 characters.
--
-- NOT run at application startup: migrations are not startup logic. Run once, by
-- hand, against an existing database and BEFORE deploying the new WAR
-- (hibernate.hbm2ddl.auto=validate refuses to start without the columns):
--   psql -d paw -f migration-026-reservation-class-info.sql
-- Idempotent and non-destructive: columns are nullable so existing rows remain valid.

BEGIN;

ALTER TABLE reservations ADD COLUMN IF NOT EXISTS class_info VARCHAR(200);
ALTER TABLE recurring_reservations ADD COLUMN IF NOT EXISTS class_info VARCHAR(200);

COMMIT;
