-- Schema productivo de Parla. Corre una sola vez al deployar sobre una base
-- vacia (PersistenceConfig#dataSourceInitializer). Solo DDL estructural: las
-- migraciones de datos nunca corren como logica de arranque de la app.

CREATE TABLE IF NOT EXISTS users (
    user_id BIGSERIAL PRIMARY KEY,
    email VARCHAR(254) NOT NULL UNIQUE,
    password VARCHAR(60),
    name VARCHAR(120) NOT NULL,
    description TEXT,
    locale VARCHAR(10) NOT NULL DEFAULT 'es',
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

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

CREATE TABLE IF NOT EXISTS images (
    image_id BIGSERIAL PRIMARY KEY,
    content_type VARCHAR(100) NOT NULL,
    size_bytes INTEGER NOT NULL,
    bytes BYTEA NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS tutor_profiles (
    tutor_id BIGINT PRIMARY KEY,
    headline VARCHAR(140),
    presentation TEXT,
    published BOOLEAN NOT NULL DEFAULT FALSE,
    minutes_per_class SMALLINT NOT NULL CHECK (minutes_per_class > 0),
    -- Solo tiene sentido si el tutor ofrece la modalidad PRESENCIAL (ver
    -- tutor_modalities): un solo lugar, aunque de ambas modalidades.
    address VARCHAR(200),
    profile_image_id BIGINT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
	FOREIGN KEY(tutor_id) REFERENCES users(user_id) ON UPDATE CASCADE ON DELETE CASCADE,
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
    state VARCHAR(20) NOT NULL DEFAULT 'confirmada',
    price NUMERIC(10,2) NOT NULL,
    currency CHAR(3) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    cancelled_at TIMESTAMPTZ,
    FOREIGN KEY(availability_id) REFERENCES availability_rules(availability_id) ON DELETE RESTRICT,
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
