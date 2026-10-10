-- Migration 010: widen tokens.token_id and tokens.user_id from INTEGER to
-- BIGINT, the type of every other id. user_id references users.user_id, a
-- BIGINT, and the Token entity maps both columns as long: without this,
-- Hibernate's schema validation rejects an existing database at startup.
-- schema.sql already creates the table with these types on an empty
-- database, so there this migration is not needed.
--
-- NOT run at application startup: migrations are not startup logic. Run
-- once, by hand, against an existing database:
--   psql -d paw2026b02 -f migration-010-tokens-bigint.sql
-- Idempotent and non-destructive: widening an integer keeps every value, and
-- altering a column or sequence to the type it already has changes nothing.

ALTER TABLE tokens ALTER COLUMN token_id TYPE BIGINT;
-- SERIAL created the sequence AS integer: without this it would still stop
-- at 2^31 - 1 even though the column now holds a BIGINT.
ALTER SEQUENCE tokens_token_id_seq AS BIGINT;
ALTER TABLE tokens ALTER COLUMN user_id TYPE BIGINT;
