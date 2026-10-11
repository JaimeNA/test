-- Migration 011: add to users the columns that came after the table was
-- created: timezone (H2.1), profile_image_id (H7.1) and native_language_code
-- (H7.2). schema.sql used to add them on every startup with ALTER TABLE; it
-- now only creates the table, already with them, on an empty database, so
-- there this migration is not needed. A database that ever started a version
-- with those ALTERs already has the three columns.
--
-- On a database older than these columns, run it before migration-004 and
-- migration-005, which copy the tutors' photos into users.profile_image_id.
--
-- NOT run at application startup: migrations are not startup logic. Run
-- once, by hand, against an existing database:
--   psql -d paw2026b02 -f migration-011-users-added-columns.sql
-- Idempotent and non-destructive: each column is added only if it is
-- missing, with the same default the application assumes for existing rows.

ALTER TABLE users ADD COLUMN IF NOT EXISTS timezone VARCHAR(50) NOT NULL DEFAULT 'America/Argentina/Buenos_Aires';
ALTER TABLE users ADD COLUMN IF NOT EXISTS profile_image_id BIGINT REFERENCES images(image_id) ON DELETE SET NULL;
ALTER TABLE users ADD COLUMN IF NOT EXISTS native_language_code VARCHAR(8);
