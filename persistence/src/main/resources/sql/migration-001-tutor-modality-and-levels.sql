-- Migracion 001: alinea una base creada con el schema anterior al schema.sql
-- actual (alta de tutor con modalidad, direccion y rango de niveles por idioma).
--
-- NO se ejecuta al arrancar la app: las migraciones no son logica de arranque.
-- Se corre a mano, una sola vez, contra la base existente:
--   psql -d paw -f migration-001-tutor-modality-and-levels.sql
-- Es idempotente y no pierde datos: solo agrega columnas y constraints.
--
-- Sobre una base vacia no hace falta: schema.sql ya crea las tablas asi.

ALTER TABLE tutor_profiles ADD COLUMN IF NOT EXISTS modality VARCHAR(20) NOT NULL DEFAULT 'VIRTUAL';
ALTER TABLE tutor_profiles ADD COLUMN IF NOT EXISTS address VARCHAR(200);

ALTER TABLE tutor_profiles DROP CONSTRAINT IF EXISTS tutor_profiles_modality_check;
ALTER TABLE tutor_profiles ADD CONSTRAINT tutor_profiles_modality_check
    CHECK (modality IN ('VIRTUAL', 'PRESENCIAL'));

-- Los perfiles que ya existian no declaraban nivel minimo: se asume que dan
-- solo el nivel que tenian cargado (min = max), que es el dato conocido.
ALTER TABLE tutor_languages ADD COLUMN IF NOT EXISTS min_level VARCHAR(2);
UPDATE tutor_languages SET min_level = max_level WHERE min_level IS NULL;
ALTER TABLE tutor_languages ALTER COLUMN min_level SET NOT NULL;

ALTER TABLE tutor_languages DROP CONSTRAINT IF EXISTS tutor_languages_min_level_check;
ALTER TABLE tutor_languages ADD CONSTRAINT tutor_languages_min_level_check
    CHECK (min_level IN ('A1', 'A2', 'B1', 'B2', 'C1', 'C2'));

ALTER TABLE tutor_languages DROP CONSTRAINT IF EXISTS tutor_languages_level_range_check;
ALTER TABLE tutor_languages ADD CONSTRAINT tutor_languages_level_range_check
    CHECK (max_level >= min_level);
