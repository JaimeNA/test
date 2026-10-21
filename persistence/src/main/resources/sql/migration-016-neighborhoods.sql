-- Migration 016: replaces tutor_profiles.address (free text) with
-- tutor_profiles.neighborhood_id, an FK to the catalog of CABA neighborhoods.
--
-- NOT run at application startup: migrations are not startup logic. Run once,
-- by hand, against an existing database:
--   psql -d paw2026b02 -f migration-016-neighborhoods.sql
--
-- It used to be numbered 002, a number migration-002-tutor-modalities.sql
-- already had. It only depends on migration-001 (which creates address), so
-- running it after 015 is safe. A database that already ran it as 002 must not
-- run it again: address no longer exists there and the rename would fail.
--
-- On an empty database it is not needed: schema.sql already creates
-- everything this way.
--
-- About existing data: address was free text and does not map 1:1 to a
-- neighborhood, so old rows are left with neighborhood_id NULL (the tutor
-- fixes their neighborhood the next time they edit the profile). The old text
-- is kept in address_legacy in case it has to be reconciled by hand; that
-- column can be dropped once everything is migrated.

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
