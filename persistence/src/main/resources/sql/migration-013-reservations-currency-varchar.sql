-- Migration 013: turn reservations.currency from CHAR(3) into VARCHAR(3).
-- Same fix as migration-012-tutor-languages-currency-varchar.sql, now that
-- Reservation is a Hibernate entity too: it maps currency as a String, and
-- Hibernate's schema validation rejects a CHAR column for it. Without this,
-- an existing database stops the application at startup. schema.sql already
-- creates the column as VARCHAR(3) on an empty database, so there this
-- migration is not needed.
--
-- NOT run at application startup: migrations are not startup logic. Run
-- once, by hand, against an existing database:
--   psql -d paw2026b02 -f migration-013-reservations-currency-varchar.sql
-- Idempotent and non-destructive: every stored code has 3 letters, so
-- dropping the CHAR padding changes no value, and altering the column to the
-- type it already has changes nothing.

ALTER TABLE reservations ALTER COLUMN currency TYPE VARCHAR(3);
