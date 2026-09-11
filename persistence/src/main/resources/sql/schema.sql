-- Schema productivo de Parla. Corre una sola vez al deployar sobre una base
-- vacia (PersistenceConfig#dataSourceInitializer). Solo DDL estructural: las
-- migraciones de datos nunca corren como logica de arranque de la app.

-- images has no FK of its own, so it goes first: users.profile_image_id
-- (H7.1) references it inline, same as tutor_profiles.profile_image_id below.
CREATE TABLE IF NOT EXISTS images (
    image_id BIGSERIAL PRIMARY KEY,
    content_type VARCHAR(100) NOT NULL,
    size_bytes INTEGER NOT NULL,
    bytes BYTEA NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS users (
    user_id BIGSERIAL PRIMARY KEY,
    email VARCHAR(254) NOT NULL UNIQUE,
    password VARCHAR(60),
    name VARCHAR(120) NOT NULL,
    description TEXT,
    locale VARCHAR(10) NOT NULL DEFAULT 'es',
    timezone VARCHAR(50) NOT NULL DEFAULT 'America/Argentina/Buenos_Aires',
    -- H7.1: every user's own profile photo, not just a tutor's (tutor_profiles
    -- keeps its own column too: existing tutor photos are copied over by a
    -- one-time migration script, never by this startup DDL).
    profile_image_id BIGINT REFERENCES images(image_id) ON DELETE SET NULL,
    -- H7.2: the language the student already speaks natively. No FK, same
    -- pattern as tutor_languages.language_code below: the Language enum is
    -- validated in the service, not the database.
    native_language_code VARCHAR(8),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- H2.1: idempotent structural migration for databases created before this
-- column existed. Pure DDL (no data copy), safe to run on every startup
-- like the CREATE TABLE IF NOT EXISTS above it.
ALTER TABLE users ADD COLUMN IF NOT EXISTS timezone VARCHAR(50) NOT NULL DEFAULT 'America/Argentina/Buenos_Aires';

-- H7.1: same idempotent-migration pattern as timezone above. The whole
-- clause (constraint included) is a no-op once the column exists, which is
-- what keeps this safe to run on every startup: there is no separate
-- ADD CONSTRAINT statement to fail with "already exists" on a second run.
ALTER TABLE users ADD COLUMN IF NOT EXISTS profile_image_id BIGINT REFERENCES images(image_id) ON DELETE SET NULL;

-- H7.2: same idempotent-migration pattern as the two columns above.
ALTER TABLE users ADD COLUMN IF NOT EXISTS native_language_code VARCHAR(8);

CREATE TABLE IF NOT EXISTS roles (
    role_id BIGSERIAL PRIMARY KEY,
    role_name VARCHAR(50) NOT NULL UNIQUE
);

CREATE TABLE IF NOT EXISTS user_roles (
    user_id BIGINT NOT NULL,
    role_id BIGINT NOT NULL,
    PRIMARY KEY (user_id, role_id),
	FOREIGN KEY(user_id) REFERENCES users(user_id) ON UPDATE CASCADE ON DELETE CASCADE,
	FOREIGN KEY(role_id) REFERENCES roles(role_id) ON UPDATE CASCADE ON DELETE CASCADE
);

-- Catalogo de los 48 barrios oficiales de la Ciudad Autonoma de Buenos Aires.
-- Es dato de catalogo, no datos de prueba: se siembra al final de este script
-- (idempotente) y la aplicacion nunca lo escribe. La FK desde tutor_profiles
-- garantiza que la ubicacion de un tutor sea siempre uno de estos, nunca texto
-- libre inventado.
CREATE TABLE IF NOT EXISTS neighborhoods (
    neighborhood_id BIGINT PRIMARY KEY,
    name VARCHAR(60) NOT NULL UNIQUE
);

CREATE TABLE IF NOT EXISTS tutor_profiles (
    tutor_id BIGINT PRIMARY KEY,
    headline VARCHAR(140),
    presentation TEXT,
    published BOOLEAN NOT NULL DEFAULT FALSE,
    minutes_per_class SMALLINT NOT NULL CHECK (minutes_per_class > 0),
    -- Solo tiene sentido si el tutor ofrece la modalidad PRESENCIAL (ver
    -- tutor_modalities): un solo barrio, aunque de ambas modalidades.
    neighborhood_id BIGINT,
    profile_image_id BIGINT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
	FOREIGN KEY(tutor_id) REFERENCES users(user_id) ON UPDATE CASCADE ON DELETE CASCADE,
	FOREIGN KEY(neighborhood_id) REFERENCES neighborhoods(neighborhood_id) ON DELETE RESTRICT,
	FOREIGN KEY(profile_image_id) REFERENCES images(image_id) ON DELETE SET NULL
);

-- Un tutor puede dar clases virtuales, presenciales o las dos: una fila por
-- modalidad que ofrece, mismo patron que tutor_languages.
CREATE TABLE IF NOT EXISTS tutor_modalities (
    tutor_id BIGINT NOT NULL,
    modality VARCHAR(20) NOT NULL,
    PRIMARY KEY (tutor_id, modality),
    CONSTRAINT tutor_modalities_check CHECK (modality IN ('VIRTUAL', 'PRESENCIAL')),
	FOREIGN KEY(tutor_id) REFERENCES tutor_profiles(tutor_id) ON UPDATE CASCADE ON DELETE CASCADE
);

-- min_level/max_level acotan el rango de niveles que el tutor da de ese idioma
-- (no el nivel que busca el alumno). Los codigos CEFR ('A1'..'C2') ordenan
-- lexicograficamente igual que su nivel real, asi que el filtro "tutores que
-- llegan al menos hasta X" es "WHERE max_level >= :level", sin columna ni
-- tabla auxiliar de orden.
CREATE TABLE IF NOT EXISTS tutor_languages (
    tutor_language_id BIGSERIAL PRIMARY KEY,
    tutor_id BIGINT NOT NULL,
    language_code VARCHAR(8) NOT NULL,
    min_level VARCHAR(2) NOT NULL CHECK (min_level IN ('A1', 'A2', 'B1', 'B2', 'C1', 'C2')),
    max_level VARCHAR(2) NOT NULL CHECK (max_level IN ('A1', 'A2', 'B1', 'B2', 'C1', 'C2')),
    hourly_rate NUMERIC(10,2) NOT NULL CHECK (hourly_rate >= 0),
    currency CHAR(3) NOT NULL,
    UNIQUE (tutor_id, language_code),
    CONSTRAINT tutor_languages_level_range_check CHECK (max_level >= min_level),
	FOREIGN KEY(tutor_id) REFERENCES tutor_profiles(tutor_id) ON UPDATE CASCADE ON DELETE CASCADE
);

-- H7.3: the languages a student is learning (not the one they already speak
-- natively — that is users.native_language_code). Same CEFR-check idea as
-- tutor_languages, but a single level (what the student is at, not a range
-- they teach) and keyed straight off users: a student has no separate
-- profile table to hang a surrogate id from, so (student_id, language_code)
-- is the PK, same pattern as tutor_modalities above.
CREATE TABLE IF NOT EXISTS student_languages (
    student_id BIGINT NOT NULL,
    language_code VARCHAR(8) NOT NULL,
    level VARCHAR(2) NOT NULL CHECK (level IN ('A1', 'A2', 'B1', 'B2', 'C1', 'C2')),
    goal TEXT,
    PRIMARY KEY (student_id, language_code),
	FOREIGN KEY(student_id) REFERENCES users(user_id) ON UPDATE CASCADE ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS availability_rules (
    availability_id BIGSERIAL PRIMARY KEY,
    tutor_id BIGINT NOT NULL,
    weekday SMALLINT NOT NULL CHECK (weekday BETWEEN 0 AND 6),
    time_start TIME NOT NULL,
    time_end TIME NOT NULL,
    valid_from DATE NOT NULL DEFAULT CURRENT_DATE,
    valid_until DATE,
    FOREIGN KEY(tutor_id) REFERENCES tutor_profiles(tutor_id) ON UPDATE CASCADE ON DELETE CASCADE,
    CHECK (time_end > time_start),
    CHECK (valid_until IS NULL OR valid_until >= valid_from)
);

CREATE TABLE IF NOT EXISTS tutor_availabilty_exceptions (
    exception_id BIGSERIAL PRIMARY KEY,
    tutor_id BIGINT NOT NULL,
    exception_date DATE NOT NULL,
    time_start TIME NOT NULL,
    time_end TIME NOT NULL,
    rationale TEXT,
    FOREIGN KEY(tutor_id) REFERENCES tutor_profiles(tutor_id) ON UPDATE CASCADE ON DELETE CASCADE,
    CHECK (
        (time_start IS NULL AND time_end IS NULL)
        OR
        (time_start IS NOT NULL AND time_end IS NOT NULL AND time_end > time_start)
    )
);

CREATE TABLE IF NOT EXISTS reservations (
    reservation_id BIGSERIAL PRIMARY KEY,
    tutor_id BIGINT NOT NULL REFERENCES users (user_id),
    student_id BIGINT NOT NULL REFERENCES users (user_id),
    language_code VARCHAR(8) NOT NULL,
    availability_id BIGINT,
    time_start TIMESTAMPTZ NOT NULL,
    time_end TIMESTAMPTZ NOT NULL,
    state VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    price NUMERIC(10,2) NOT NULL,
    currency CHAR(3) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    cancelled_at TIMESTAMPTZ,
    FOREIGN KEY(availability_id) REFERENCES availability_rules(availability_id) ON DELETE RESTRICT,
    CHECK (state IN ('PENDING', 'CONFIRMED', 'CANCELLED')),
    CHECK (time_end > time_start),
    CHECK (price IS NULL OR price >= 0)
);


CREATE INDEX IF NOT EXISTS idx_tutor_profiles_published
    ON tutor_profiles (published);

CREATE INDEX IF NOT EXISTS idx_tutor_languages_search
    ON tutor_languages (language_code, hourly_rate);

CREATE INDEX IF NOT EXISTS idx_tutor_languages_tutor_id
    ON tutor_languages (tutor_id);

CREATE INDEX IF NOT EXISTS idx_availability_rules_tutor_id
    ON availability_rules (tutor_id);

CREATE INDEX IF NOT EXISTS idx_availability_rules_search
    ON availability_rules (tutor_id, weekday, valid_from, valid_until);

CREATE INDEX IF NOT EXISTS idx_exceptions_tutor_date
    ON tutor_availabilty_exceptions (tutor_id, exception_date);

CREATE INDEX IF NOT EXISTS idx_reservations_tutor_time
    ON reservations (tutor_id, time_start, time_end);

CREATE INDEX IF NOT EXISTS idx_reservations_student_time
    ON reservations (student_id, time_start, time_end);

CREATE INDEX IF NOT EXISTS idx_reservations_availability_id
    ON reservations (availability_id);

-- Catalogo de roles: sin estas dos filas la app no arranca en un estado
-- funcional. Es dato de catalogo, no datos de prueba, por eso vive en el
-- schema. DataSourceInitializer corre este script en
-- cada arranque (no solo en el primer deploy), asi que el insert tiene que
-- ser idempotente. "WHERE NOT EXISTS" en vez de "ON CONFLICT" porque este
-- mismo schema.sql corre tambien contra HSQLDB en los tests, que no
-- soporta ON CONFLICT ni en modo de sintaxis Postgres. El FROM (VALUES ...)
-- es porque, a diferencia de Postgres, HSQLDB no permite un SELECT sin FROM.
INSERT INTO roles (role_name)
SELECT 'ROLE_STUDENT' FROM (VALUES (0)) AS dummy (x)
WHERE NOT EXISTS (SELECT 1 FROM roles WHERE role_name = 'ROLE_STUDENT');

INSERT INTO roles (role_name)
SELECT 'ROLE_TUTOR' FROM (VALUES (0)) AS dummy (x)
WHERE NOT EXISTS (SELECT 1 FROM roles WHERE role_name = 'ROLE_TUTOR');

-- Catalogo de barrios de CABA (48, orden alfabetico = orden de id). Mismo
-- criterio que roles: dato de catalogo en el schema, insert idempotente. Se
-- siembra entero solo si la tabla esta vacia; si ya tiene filas no se toca.
-- Fuente: nombres oficiales del GCBA (data.buenosaires.gob.ar/dataset/barrios).
-- TRIM del nombre: HSQLDB tipa la columna del VALUES como CHAR(n) (n = la cadena
-- mas larga) y rellena con espacios; sin el TRIM las filas quedan con padding.
-- En Postgres el TRIM es un no-op (los literales ya son text sin relleno).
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
