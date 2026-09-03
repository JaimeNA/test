-- Migracion 002: un tutor puede ofrecer mas de una modalidad (antes era una
-- sola columna en tutor_profiles). Mueve el dato existente a la tabla nueva
-- tutor_modalities antes de borrar la columna vieja.
--
-- NO se ejecuta al arrancar la app: las migraciones no son logica de arranque.
-- Se corre a mano, una sola vez, contra la base existente:
--   psql -d paw -f migration-002-tutor-modalities.sql
--
-- Sobre una base vacia no hace falta: schema.sql ya crea las tablas asi.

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
