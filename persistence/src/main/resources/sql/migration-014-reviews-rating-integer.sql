-- Migration 014: turn reviews.rating from SMALLINT into INTEGER.
-- Review.rating is a Hibernate-mapped Java int, whose default JDBC type is
-- INTEGER regardless of any @Column(columnDefinition=...) override: that
-- override only steers DDL generation, never schema validation. Against
-- PostgreSQL, Hibernate's schema validation reads the real driver metadata
-- (SMALLINT reports as java.sql.Types.SMALLINT) and rejects the mismatch at
-- startup. HSQLDB's test database never catches this because the test
-- config does not validate it the same way. schema.sql already creates the
-- column as INTEGER on an empty database, so there this migration is not
-- needed.
--
-- NOT run at application startup: migrations are not startup logic. Run
-- once, by hand, against an existing database:
--   psql -d paw2026b02 -f migration-014-reviews-rating-integer.sql
-- Idempotent and non-destructive: widening SMALLINT to INTEGER keeps every
-- stored value exactly as it is, and altering the column to the type it
-- already has changes nothing.

ALTER TABLE reviews ALTER COLUMN rating TYPE INTEGER;
