-- Migration 017: certificates of the languages a tutor teaches. Creates the
-- certificates table (the files) and adds to tutor_languages the reference to
-- its certificate and whether it is verified. schema.sql already creates both
-- on an empty database, so there this migration is not needed.
--
-- Run it BEFORE deploying the version that maps these columns: Hibernate
-- validates the schema on startup and the application does not start without
-- them.
--
-- NOT run at application startup: migrations are not startup logic. Run
-- once, by hand, against an existing database:
--   psql -d paw2026b02 -f migration-017-tutor-language-certificates.sql
-- Idempotent and non-destructive: it only adds. Every existing language is
-- left without a certificate and unverified.

CREATE TABLE IF NOT EXISTS certificates (
    certificate_id BIGSERIAL PRIMARY KEY,
    content_type VARCHAR(100) NOT NULL,
    size_bytes INTEGER NOT NULL,
    bytes BYTEA NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

ALTER TABLE tutor_languages ADD COLUMN IF NOT EXISTS certificate_id BIGINT
    REFERENCES certificates(certificate_id) ON DELETE SET NULL;
ALTER TABLE tutor_languages ADD COLUMN IF NOT EXISTS certificate_verified BOOLEAN NOT NULL DEFAULT FALSE;

ALTER TABLE tutor_languages DROP CONSTRAINT IF EXISTS tutor_languages_verified_needs_certificate;
ALTER TABLE tutor_languages ADD CONSTRAINT tutor_languages_verified_needs_certificate
    CHECK (certificate_id IS NOT NULL OR certificate_verified = FALSE);
