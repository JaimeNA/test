-- Migration 024
--
-- NOT run at application startup: migrations are not startup logic. Run
-- once, by hand, against an existing database and BEFORE deploying the new
-- WAR (hibernate.hbm2ddl.auto=validate refuses to start without the columns):
--   psql -d paw2026b02 -f migration-022-tutor-advance-days.sql
-- Idempotent and non-destructive: columns are added with defaults (1 and 30)
-- for existing rows.

ALTER TABLE notifications DROP CONSTRAINT IF EXISTS notifications_type_check;

ALTER TABLE notifications ADD CONSTRAINT notifications_type_check
    CHECK (type IN ('RESERVATION_REQUESTED', 'RESERVATION_CONFIRMED', 'RESERVATION_REJECTED',
                    'RESERVATION_CANCELLED_BY_TUTOR', 'RESERVATION_CANCELLED_BY_STUDENT',
                    'RESERVATION_REMINDER_STUDENT', 'RESERVATION_REMINDER_TUTOR',
                    'REQUEST_EXPIRED_STUDENT', 'REQUEST_EXPIRED_TUTOR',
                    'CLASS_COMPLETED_REVIEW', 'REVIEW_RECEIVED', 'MADE_ADMIN'));