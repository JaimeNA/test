-- Catalog data the application needs to work (roles, neighborhoods). Kept
-- apart from schema.sql, which only describes the structure. Runs right
-- after it, on every startup, from the same DataSourceInitializer
-- (WebConfig, and TestPersistenceConfig in the tests), so every insert has
-- to be idempotent.

-- Role catalog: without these rows the app does not start in a working
-- state. "WHERE NOT EXISTS"
-- instead of "ON CONFLICT" because this same script also runs against
-- HSQLDB in the tests, which does not support ON CONFLICT even in Postgres
-- syntax mode. The FROM (VALUES ...) is there because, unlike Postgres,
-- HSQLDB does not allow a SELECT without FROM.
INSERT INTO roles (role_name)
SELECT 'ROLE_STUDENT' FROM (VALUES (0)) AS dummy (x)
WHERE NOT EXISTS (SELECT 1 FROM roles WHERE role_name = 'ROLE_STUDENT');

INSERT INTO roles (role_name)
SELECT 'ROLE_TUTOR' FROM (VALUES (0)) AS dummy (x)
WHERE NOT EXISTS (SELECT 1 FROM roles WHERE role_name = 'ROLE_TUTOR');

INSERT INTO roles (role_name)
SELECT 'ROLE_ADMIN' FROM (VALUES (0)) AS dummy (x)
WHERE NOT EXISTS (SELECT 1 FROM roles WHERE role_name = 'ROLE_ADMIN');

-- Neighborhood catalog for CABA (48, alphabetical order = id order). Same
-- criterion as roles: idempotent insert. Seeded
-- whole only if the table is empty; if it already has rows it is left alone.
-- Source: official GCBA names (data.buenosaires.gob.ar/dataset/barrios).
-- TRIM on the name: HSQLDB types the VALUES column as CHAR(n) (n = the longest
-- string) and pads with spaces; without the TRIM the rows keep the padding.
-- On Postgres the TRIM is a no-op (the literals are already unpadded text).
INSERT INTO neighborhoods (neighborhood_id, name)
SELECT v.id, TRIM(v.name) FROM (VALUES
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
