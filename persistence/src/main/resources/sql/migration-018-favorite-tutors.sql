-- Migration 018: tutors a student marked as favorite. schema.sql already
-- creates the table on an empty database, so there this migration is not
-- needed.
--
-- NOT run at application startup: migrations are not startup logic. Run
-- once, by hand, against an existing database:
--   psql -d paw2026b02 -f migration-018-favorite-tutors.sql
-- Idempotent and non-destructive: it only creates.

CREATE TABLE IF NOT EXISTS favorite_tutors (
    student_id BIGINT NOT NULL,
    tutor_id BIGINT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (student_id, tutor_id),
    CONSTRAINT favorite_tutors_not_self CHECK (student_id <> tutor_id),
    FOREIGN KEY(student_id) REFERENCES users(user_id) ON UPDATE CASCADE ON DELETE CASCADE,
    FOREIGN KEY(tutor_id) REFERENCES tutor_profiles(tutor_id) ON UPDATE CASCADE ON DELETE CASCADE
);
