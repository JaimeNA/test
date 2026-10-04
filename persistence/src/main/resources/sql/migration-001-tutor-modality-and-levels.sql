-- Migration 001: brings a database created with the previous schema up to the
-- current schema.sql (tutor sign-up with modality, address and a level range
-- per language).
--
-- NOT run at application startup: migrations are not startup logic. Run once,
-- by hand, against an existing database:
--   psql -d paw -f migration-001-tutor-modality-and-levels.sql
-- Idempotent and non-destructive: it only adds columns and constraints.
--
-- On an empty database it is not needed: schema.sql already creates the
-- tables this way.

ALTER TABLE tutor_profiles ADD COLUMN IF NOT EXISTS modality VARCHAR(20) NOT NULL DEFAULT 'VIRTUAL';
ALTER TABLE tutor_profiles ADD COLUMN IF NOT EXISTS address VARCHAR(200);

ALTER TABLE tutor_profiles DROP CONSTRAINT IF EXISTS tutor_profiles_modality_check;
ALTER TABLE tutor_profiles ADD CONSTRAINT tutor_profiles_modality_check
    CHECK (modality IN ('VIRTUAL', 'PRESENCIAL'));

-- Existing profiles never declared a minimum level: they are assumed to teach
-- only the level they had stored (min = max), which is the known value.
ALTER TABLE tutor_languages ADD COLUMN IF NOT EXISTS min_level VARCHAR(2);
UPDATE tutor_languages SET min_level = max_level WHERE min_level IS NULL;
ALTER TABLE tutor_languages ALTER COLUMN min_level SET NOT NULL;

ALTER TABLE tutor_languages DROP CONSTRAINT IF EXISTS tutor_languages_min_level_check;
ALTER TABLE tutor_languages ADD CONSTRAINT tutor_languages_min_level_check
    CHECK (min_level IN ('A1', 'A2', 'B1', 'B2', 'C1', 'C2'));

ALTER TABLE tutor_languages DROP CONSTRAINT IF EXISTS tutor_languages_level_range_check;
ALTER TABLE tutor_languages ADD CONSTRAINT tutor_languages_level_range_check
    CHECK (max_level >= min_level);
