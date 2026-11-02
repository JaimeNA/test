-- Migration 022: remove unused table
--
-- NOT run at application startup: migrations are not startup logic. Run
-- once, by hand, against an existing database and BEFORE deploying the new
-- WAR (hibernate.hbm2ddl.auto=validate refuses to start without the columns):
--   psql -d paw2026b02 -f migration-022-tutor-advance-days.sql
-- Idempotent and non-destructive: columns are added with defaults (1 and 30)
-- for existing rows.

DROP TABLE tutor_availabilty_exceptions;

ALTER TABLE users ADD COLUMN IF NOT EXISTS reminder_mails BOOLEAN NOT NULL DEFAULT true;