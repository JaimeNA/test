-- Parla's production schema. Runs once when deploying on an empty database
-- (PersistenceConfig#dataSourceInitializer). Structural DDL only: data
-- migrations never run as application startup logic.

-- images has no FK of its own, so it goes first: users.profile_image_id
-- (H7.1) references it inline.
CREATE TABLE IF NOT EXISTS images (
    image_id BIGSERIAL PRIMARY KEY,
    content_type VARCHAR(100) NOT NULL,
    size_bytes INTEGER NOT NULL,
    bytes BYTEA NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- A tutor's proof of level for one language they teach (a PDF or an image).
-- Its own table, like images: tutor listings load tutor_languages and must
-- never load the bytes. Goes before tutor_languages, which references it.
-- Added after the first deploy: migration-017-tutor-language-certificates.sql
-- creates it on an existing database.
CREATE TABLE IF NOT EXISTS certificates (
    certificate_id BIGSERIAL PRIMARY KEY,
    content_type VARCHAR(100) NOT NULL,
    size_bytes INTEGER NOT NULL,
    bytes BYTEA NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- timezone, profile_image_id and native_language_code came after the table:
-- migration-011-users-added-columns.sql adds them to a database created before.
CREATE TABLE IF NOT EXISTS users (
    user_id BIGSERIAL PRIMARY KEY,
    email VARCHAR(254) NOT NULL UNIQUE,
    password VARCHAR(60),
    name VARCHAR(120) NOT NULL,
    description TEXT,
    locale VARCHAR(10) NOT NULL DEFAULT 'es',
    timezone VARCHAR(50) NOT NULL DEFAULT 'America/Argentina/Buenos_Aires',
    -- H7.1: the user's one and only profile photo, shown on their account and
    -- on their tutor page alike (tutor_profiles used to carry a second copy:
    -- migration-005 folds it into this column and drops it).
    profile_image_id BIGINT REFERENCES images(image_id) ON DELETE SET NULL,
    -- H7.2: the language the student already speaks natively. No FK, same
    -- pattern as tutor_languages.language_code below: the Language enum is
    -- validated in the service, not the database.
    native_language_code VARCHAR(8),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
	enabled BOOLEAN NOT NULL DEFAULT false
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

-- Catalog of the 48 official neighborhoods of the City of Buenos Aires.
-- Catalog data, not test data: seeded at the end of this script (idempotent)
-- and never written by the application. The FK from tutor_profiles
-- guarantees a tutor's location is always one of these, never made-up free
-- text.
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
    -- Only meaningful if the tutor offers the PRESENCIAL modality (see
    -- tutor_modalities): a single neighborhood, even when offering both.
    neighborhood_id BIGINT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
	FOREIGN KEY(tutor_id) REFERENCES users(user_id) ON UPDATE CASCADE ON DELETE CASCADE,
	FOREIGN KEY(neighborhood_id) REFERENCES neighborhoods(neighborhood_id) ON DELETE RESTRICT
);

-- A tutor can teach online, in person or both: one row per modality they
-- offer, same pattern as tutor_languages.
CREATE TABLE IF NOT EXISTS tutor_modalities (
    tutor_id BIGINT NOT NULL,
    modality VARCHAR(20) NOT NULL,
    PRIMARY KEY (tutor_id, modality),
    CONSTRAINT tutor_modalities_check CHECK (modality IN ('VIRTUAL', 'PRESENCIAL')),
	FOREIGN KEY(tutor_id) REFERENCES tutor_profiles(tutor_id) ON UPDATE CASCADE ON DELETE CASCADE
);

-- What a tutor specializes in (business, exams, legal...): one row per
-- category, same pattern as tutor_modalities. The values mirror the
-- TutorCategory enum. How many a tutor may carry (TutorCategory.MAX_PER_TUTOR)
-- is enforced by the form and the service, not here: a CHECK cannot count the
-- rows of its own table.
CREATE TABLE IF NOT EXISTS tutor_categories (
    tutor_id BIGINT NOT NULL,
    category VARCHAR(30) NOT NULL,
    PRIMARY KEY (tutor_id, category),
    CONSTRAINT tutor_categories_check CHECK (category IN (
        'BUSINESS', 'INTERNATIONAL_EXAM', 'TRAVEL_TOURISM', 'MIGRATION', 'CITIZENSHIP',
        'CONVERSATION', 'JOB_INTERVIEWS', 'TECH_IT', 'LEGAL', 'HEALTH', 'CUSTOMER_SERVICE',
        'PUBLIC_SPEAKING_PRO', 'PUBLIC_SPEAKING_EVENTS', 'WRITING', 'ACADEMIC')),
	FOREIGN KEY(tutor_id) REFERENCES tutor_profiles(tutor_id) ON UPDATE CASCADE ON DELETE CASCADE
);

-- Tutors a student marked as favorite: any number per student, one row per
-- pair. A tutor cannot favorite themselves. Owned by TutorDao: the listing
-- filter lives in the tutor search. Added after the tables above: a database
-- created before gets it from migration-018-favorite-tutors.sql.
CREATE TABLE IF NOT EXISTS favorite_tutors (
    student_id BIGINT NOT NULL,
    tutor_id BIGINT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (student_id, tutor_id),
    CONSTRAINT favorite_tutors_not_self CHECK (student_id <> tutor_id),
    FOREIGN KEY(student_id) REFERENCES users(user_id) ON UPDATE CASCADE ON DELETE CASCADE,
    FOREIGN KEY(tutor_id) REFERENCES tutor_profiles(tutor_id) ON UPDATE CASCADE ON DELETE CASCADE
);

-- min_level/max_level bound the range of levels the tutor teaches for that
-- language (not the level the student is after). CEFR codes ('A1'..'C2')
-- sort lexicographically the same as their actual level, so the filter
-- "tutors that reach at least X" is "WHERE max_level >= :level", with no
-- auxiliary ordering column or table. currency is VARCHAR, not CHAR, because
-- Hibernate's schema validation rejects CHAR for a String: a database created
-- with CHAR(3) is converted by migration-012-tutor-languages-currency-varchar.sql.
-- certificate_id/certificate_verified came after the table: a database created
-- before gets them from migration-017-tutor-language-certificates.sql.
CREATE TABLE IF NOT EXISTS tutor_languages (
    tutor_language_id BIGSERIAL PRIMARY KEY,
    tutor_id BIGINT NOT NULL,
    language_code VARCHAR(8) NOT NULL,
    min_level VARCHAR(2) NOT NULL CHECK (min_level IN ('A1', 'A2', 'B1', 'B2', 'C1', 'C2')),
    max_level VARCHAR(2) NOT NULL CHECK (max_level IN ('A1', 'A2', 'B1', 'B2', 'C1', 'C2')),
    hourly_rate NUMERIC(10,2) NOT NULL CHECK (hourly_rate >= 0),
    currency VARCHAR(3) NOT NULL,
    certificate_id BIGINT REFERENCES certificates(certificate_id) ON DELETE SET NULL,
    certificate_verified BOOLEAN NOT NULL DEFAULT FALSE,
    UNIQUE (tutor_id, language_code),
    CONSTRAINT tutor_languages_level_range_check CHECK (max_level >= min_level),
    -- Only a stored certificate can be verified.
    CONSTRAINT tutor_languages_verified_needs_certificate
        CHECK (certificate_id IS NOT NULL OR certificate_verified = FALSE),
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

-- currency is VARCHAR, not CHAR, same reason as tutor_languages.currency
-- above: Hibernate's schema validation rejects CHAR for a String field. A
-- database created with CHAR(3) is converted by
-- migration-013-reservations-currency-varchar.sql.
CREATE TABLE IF NOT EXISTS reservations (
    reservation_id BIGSERIAL PRIMARY KEY,
    tutor_id BIGINT NOT NULL REFERENCES users (user_id) ON DELETE CASCADE,
    student_id BIGINT NOT NULL REFERENCES users (user_id) ON DELETE CASCADE,
    language_code VARCHAR(8) NOT NULL,
    availability_id BIGINT,
    time_start TIMESTAMPTZ NOT NULL,
    time_end TIMESTAMPTZ NOT NULL,
    state VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    price NUMERIC(10,2) NOT NULL,
    currency VARCHAR(3) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    cancelled_at TIMESTAMPTZ,
    FOREIGN KEY(availability_id) REFERENCES availability_rules(availability_id) ON DELETE RESTRICT,
    CHECK (state IN ('PENDING', 'CONFIRMED', 'CANCELLED')),
    CHECK (time_end > time_start),
    CHECK (price IS NULL OR price >= 0)
);

CREATE TABLE IF NOT EXISTS recurring_reservations (
    recurring_reservation_id BIGSERIAL PRIMARY KEY,
    tutor_id BIGINT NOT NULL REFERENCES users (user_id),
    student_id BIGINT NOT NULL REFERENCES users (user_id),
    language_code VARCHAR(8) NOT NULL,
    weekday SMALLINT NOT NULL CHECK (weekday BETWEEN 0 AND 6),
    time_start TIME NOT NULL,
    time_end TIME NOT NULL,
    first_class_date DATE NOT NULL,
    state VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    price NUMERIC(10,2) NOT NULL,
    currency VARCHAR(3) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    cancelled_at TIMESTAMPTZ,
    CHECK (state IN ('PENDING', 'CONFIRMED', 'CANCELLED')),
    CHECK (time_end > time_start),
    CHECK (price >= 0)
);

-- H8.1: a CONFIRMED class that actually happened, recorded independently of
-- the reservations row so it survives that row being cancelled/deleted
-- afterwards — this is what lets a student review a tutor even after
-- cancelling a *different, later* booking with them.
CREATE TABLE IF NOT EXISTS class_records (
    reservation_id BIGINT PRIMARY KEY,
    tutor_id BIGINT NOT NULL REFERENCES users(user_id) ON DELETE CASCADE,
    student_id BIGINT NOT NULL REFERENCES users(user_id) ON DELETE CASCADE,
    time_end TIMESTAMPTZ NOT NULL,
    -- When the student was invited to review this class (see ReservationDao);
    -- NULL until the invitation went out. A database created before this
    -- column gets it from migration-019-notifications.sql.
    review_prompted_at TIMESTAMPTZ
);

-- In-app notifications (the bell). reservation_id / recurring_reservation_id
-- have no foreign key on purpose: cancelling or expiring a reservation
-- deletes its row and the notification about it has to survive. Owned by
-- NotificationDao.
CREATE TABLE IF NOT EXISTS notifications (
    notification_id BIGSERIAL PRIMARY KEY,
    recipient_id BIGINT NOT NULL REFERENCES users (user_id) ON DELETE CASCADE,
    actor_id BIGINT NOT NULL REFERENCES users (user_id) ON DELETE CASCADE,
    type VARCHAR(40) NOT NULL,
    reservation_id BIGINT,
    recurring_reservation_id BIGINT,
    class_time TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    read_at TIMESTAMPTZ,
    CHECK (type IN ('RESERVATION_REQUESTED', 'RESERVATION_CONFIRMED', 'RESERVATION_REJECTED',
                    'RESERVATION_CANCELLED_BY_TUTOR', 'RESERVATION_CANCELLED_BY_STUDENT',
                    'RESERVATION_REMINDER_STUDENT', 'RESERVATION_REMINDER_TUTOR',
                    'REQUEST_EXPIRED_STUDENT', 'REQUEST_EXPIRED_TUTOR',
                    'CLASS_COMPLETED_REVIEW', 'REVIEW_RECEIVED')),
    CHECK (reservation_id IS NULL OR recurring_reservation_id IS NULL)
);

CREATE TABLE IF NOT EXISTS reviews (
    review_id BIGSERIAL PRIMARY KEY,
    tutor_id BIGINT NOT NULL REFERENCES tutor_profiles(tutor_id) ON DELETE CASCADE,
    student_id BIGINT NOT NULL REFERENCES users(user_id) ON DELETE CASCADE,
    rating INTEGER NOT NULL CHECK (rating BETWEEN 1 AND 5),
    comment VARCHAR(1000),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (tutor_id, student_id)
);

-- BIGINT like every other id: user_id references users.user_id, a BIGINT.
-- Databases created with the old INTEGER columns are widened by
-- migration-010-tokens-bigint.sql (run once, by hand).
CREATE TABLE IF NOT EXISTS tokens (
	token_id BIGSERIAL PRIMARY KEY,
	user_id BIGINT NOT NULL,
	token VARCHAR(255) NOT NULL UNIQUE,
    type VARCHAR(20) NOT NULL DEFAULT 'RESET_PASSWORD',
	expiration_date TIMESTAMP NOT NULL,
    CONSTRAINT token_type_check CHECK (type IN ('RESET_PASSWORD', 'VERIFICATION')),
	FOREIGN KEY(user_id) REFERENCES users(user_id) ON UPDATE CASCADE ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS review_reports (
	review_report_id BIGSERIAL PRIMARY KEY,
	review_id BIGINT NOT NULL,
	reporter_user_id BIGINT NOT NULL,
	created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
	FOREIGN KEY(review_id) REFERENCES reviews(review_id) ON UPDATE CASCADE ON DELETE CASCADE,
	FOREIGN KEY(reporter_user_id) REFERENCES users(user_id) ON UPDATE CASCADE ON DELETE CASCADE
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

CREATE INDEX IF NOT EXISTS idx_class_records_student_tutor
    ON class_records (student_id, tutor_id);

CREATE INDEX IF NOT EXISTS idx_notifications_recipient_created
    ON notifications (recipient_id, created_at DESC, notification_id DESC);

CREATE INDEX IF NOT EXISTS idx_reviews_tutor_updated
    ON reviews (tutor_id, updated_at DESC);

CREATE INDEX IF NOT EXISTS idx_recurring_reservations_tutor_id
    ON recurring_reservations (tutor_id);

CREATE INDEX IF NOT EXISTS idx_recurring_reservations_student_id
    ON recurring_reservations (student_id);

CREATE INDEX IF NOT EXISTS idx_recurring_reservations_tutor_weekday
    ON recurring_reservations (tutor_id, weekday);

-- Role catalog: without these two rows the app does not start in a working
-- state. Catalog data, not test data, which is why it lives in the schema.
-- DataSourceInitializer runs this script on every startup (not only on the
-- first deploy), so the insert has to be idempotent. "WHERE NOT EXISTS"
-- instead of "ON CONFLICT" because this same schema.sql also runs against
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
-- criterion as roles: catalog data in the schema, idempotent insert. Seeded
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
