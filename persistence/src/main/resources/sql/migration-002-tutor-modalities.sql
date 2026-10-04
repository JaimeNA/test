-- Migration 002: a tutor can offer more than one modality (it used to be a
-- single column in tutor_profiles). Moves the existing value to the new
-- tutor_modalities table before dropping the old column.
--
-- NOT run at application startup: migrations are not startup logic. Run once,
-- by hand, against an existing database:
--   psql -d paw -f migration-002-tutor-modalities.sql
--
-- On an empty database it is not needed: schema.sql already creates the
-- tables this way.

CREATE TABLE IF NOT EXISTS tutor_modalities (
    tutor_id BIGINT NOT NULL,
    modality VARCHAR(20) NOT NULL,
    PRIMARY KEY (tutor_id, modality),
    CONSTRAINT tutor_modalities_check CHECK (modality IN ('VIRTUAL', 'PRESENCIAL')),
    FOREIGN KEY(tutor_id) REFERENCES tutor_profiles(tutor_id) ON UPDATE CASCADE ON DELETE CASCADE
);

INSERT INTO tutor_modalities (tutor_id, modality)
SELECT tutor_id, modality FROM tutor_profiles
WHERE NOT EXISTS (
    SELECT 1 FROM tutor_modalities m
    WHERE m.tutor_id = tutor_profiles.tutor_id AND m.modality = tutor_profiles.modality
);

ALTER TABLE tutor_profiles DROP CONSTRAINT IF EXISTS tutor_profiles_modality_check;
ALTER TABLE tutor_profiles DROP COLUMN IF EXISTS modality;
