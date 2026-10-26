-- Migration 020: Add admin role
--
-- NOT run at application startup: migrations are not startup logic. Run
-- once, by hand, against an existing database and BEFORE deploying the new
-- WAR (hibernate.hbm2ddl.auto=validate refuses to start without the column):
--   psql -d paw2026b02 -f migration-020-notifications.sql
-- Non-destructive: it adds a column and fills it, it never removes data.

INSERT INTO roles (role_name)
SELECT 'ROLE_ADMIN' FROM (VALUES (0)) AS dummy (x)
WHERE NOT EXISTS (SELECT 1 FROM roles WHERE role_name = 'ROLE_ADMIN');

ALTER TABLE reservations
    DROP CONSTRAINT IF EXISTS reservations_tutor_id_fkey,
    DROP CONSTRAINT IF EXISTS reservations_student_id_fkey;

ALTER TABLE reservations
    ADD CONSTRAINT reservations_tutor_id_fkey
        FOREIGN KEY (tutor_id) REFERENCES users (user_id) ON DELETE CASCADE,
    ADD CONSTRAINT reservations_student_id_fkey
        FOREIGN KEY (student_id) REFERENCES users (user_id) ON DELETE CASCADE;