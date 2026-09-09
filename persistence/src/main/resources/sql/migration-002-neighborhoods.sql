-- Migracion 002: reemplaza tutor_profiles.address (texto libre) por
-- tutor_profiles.neighborhood_id, una FK al catalogo de barrios de CABA.
--
-- NO se ejecuta al arrancar la app: las migraciones no son logica de arranque.
-- Se corre a mano, una sola vez, contra la base existente:
--   psql -d paw2026b02 -f migration-002-neighborhoods.sql
--
-- Sobre una base vacia no hace falta: schema.sql ya crea todo asi.
--
-- Sobre los datos existentes: address era texto libre y no mapea 1:1 a un
-- barrio, asi que las filas viejas quedan con neighborhood_id NULL (el tutor
-- corrige su barrio la proxima vez que edita el perfil). El texto viejo se
-- conserva en address_legacy por si hace falta reconciliarlo a mano; se puede
-- borrar esa columna una vez migrado todo.

CREATE TABLE IF NOT EXISTS neighborhoods (
    neighborhood_id BIGINT PRIMARY KEY,
    name VARCHAR(60) NOT NULL UNIQUE
);

INSERT INTO neighborhoods (neighborhood_id, name)
SELECT v.id, v.name FROM (VALUES
    (1, 'Agronomía'), (2, 'Almagro'), (3, 'Balvanera'), (4, 'Barracas'),
    (5, 'Belgrano'), (6, 'Boedo'), (7, 'Caballito'), (8, 'Chacarita'),
    (9, 'Coghlan'), (10, 'Colegiales'), (11, 'Constitución'), (12, 'Flores'),
    (13, 'Floresta'), (14, 'La Boca'), (15, 'La Paternal'), (16, 'Liniers'),
    (17, 'Mataderos'), (18, 'Monserrat'), (19, 'Monte Castro'), (20, 'Nueva Pompeya'),
    (21, 'Núñez'), (22, 'Palermo'), (23, 'Parque Avellaneda'), (24, 'Parque Chacabuco'),
    (25, 'Parque Chas'), (26, 'Parque Patricios'), (27, 'Puerto Madero'), (28, 'Recoleta'),
    (29, 'Retiro'), (30, 'Saavedra'), (31, 'San Cristóbal'), (32, 'San Nicolás'),
    (33, 'San Telmo'), (34, 'Vélez Sarsfield'), (35, 'Versalles'), (36, 'Villa Crespo'),
    (37, 'Villa del Parque'), (38, 'Villa Devoto'), (39, 'Villa General Mitre'), (40, 'Villa Lugano'),
    (41, 'Villa Luro'), (42, 'Villa Ortúzar'), (43, 'Villa Pueyrredón'), (44, 'Villa Real'),
    (45, 'Villa Riachuelo'), (46, 'Villa Santa Rita'), (47, 'Villa Soldati'), (48, 'Villa Urquiza')
) AS v (id, name)
WHERE NOT EXISTS (SELECT 1 FROM neighborhoods);

ALTER TABLE tutor_profiles RENAME COLUMN address TO address_legacy;
ALTER TABLE tutor_profiles ADD COLUMN IF NOT EXISTS neighborhood_id BIGINT;
ALTER TABLE tutor_profiles DROP CONSTRAINT IF EXISTS tutor_profiles_neighborhood_id_fkey;
ALTER TABLE tutor_profiles ADD CONSTRAINT tutor_profiles_neighborhood_id_fkey
    FOREIGN KEY (neighborhood_id) REFERENCES neighborhoods (neighborhood_id) ON DELETE RESTRICT;
