-- Migration 019: in-app notifications. schema.sql already creates the
-- notifications table (and the new indexes) on startup, so this migration
-- only changes what already exists: class_records gains review_prompted_at.
--
-- NOT run at application startup: migrations are not startup logic. Run
-- once, by hand, against an existing database and BEFORE deploying the new
-- WAR (hibernate.hbm2ddl.auto=validate refuses to start without the column):
--   psql -d paw2026b02 -f migration-019-notifications.sql
-- Non-destructive: it adds a column and fills it, it never removes data.

ALTER TABLE class_records ADD COLUMN IF NOT EXISTS review_prompted_at TIMESTAMPTZ;

-- Backfill: without it the first sweep would invite students to review every
-- class that ever happened. Classes that have not ended yet stay NULL, as
-- they must still get their invitation once they do.
UPDATE class_records
SET review_prompted_at = now()
WHERE review_prompted_at IS NULL AND time_end <= now();
