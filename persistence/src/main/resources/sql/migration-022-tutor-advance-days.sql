-- Migration 022: add min_advance_days and max_advance_days to tutor_profiles
--
-- NOT run at application startup: migrations are not startup logic. Run
-- once, by hand, against an existing database and BEFORE deploying the new
-- WAR (hibernate.hbm2ddl.auto=validate refuses to start without the columns):
--   psql -d paw2026b02 -f migration-022-tutor-advance-days.sql
-- Idempotent and non-destructive: columns are added with defaults (1 and 30)
-- for existing rows.

ALTER TABLE tutor_profiles ADD COLUMN IF NOT EXISTS min_advance_days INT NOT NULL DEFAULT 1 CHECK (min_advance_days >= 1 AND min_advance_days <= 30);
ALTER TABLE tutor_profiles ADD COLUMN IF NOT EXISTS max_advance_days INT NOT NULL DEFAULT 30 CHECK (max_advance_days >= 1 AND max_advance_days <= 365);
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'tutor_profiles_advance_days_order') THEN
        ALTER TABLE tutor_profiles ADD CONSTRAINT tutor_profiles_advance_days_order CHECK (min_advance_days <= max_advance_days);
    END IF;
END $$;
