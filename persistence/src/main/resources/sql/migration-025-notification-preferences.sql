-- Migration 025: notification preferences by category. Replaces users.reminder_mails
-- (which only silenced reminder mails) with one switch per category; each one
-- silences both the mail and the in-app notification.
--
-- NOT run at application startup: migrations are not startup logic. Run once, by
-- hand, against an existing database and BEFORE deploying the new WAR
-- (hibernate.hbm2ddl.auto=validate refuses to start without the columns):
--   psql -d paw2026b02 -f migration-025-notification-preferences.sql
-- Non-destructive: reminder_mails is copied into notify_reminders before it is
-- dropped, in the same transaction. Safe to run twice: the copy only happens
-- while the old column still exists.

BEGIN;

ALTER TABLE users ADD COLUMN IF NOT EXISTS notify_reservations BOOLEAN NOT NULL DEFAULT true;
ALTER TABLE users ADD COLUMN IF NOT EXISTS notify_cancellations BOOLEAN NOT NULL DEFAULT true;
ALTER TABLE users ADD COLUMN IF NOT EXISTS notify_reminders BOOLEAN NOT NULL DEFAULT true;
ALTER TABLE users ADD COLUMN IF NOT EXISTS notify_reviews BOOLEAN NOT NULL DEFAULT true;

DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM information_schema.columns
               WHERE table_name = 'users' AND column_name = 'reminder_mails') THEN
        UPDATE users SET notify_reminders = reminder_mails;
        ALTER TABLE users DROP COLUMN reminder_mails;
    END IF;
END $$;

COMMIT;
