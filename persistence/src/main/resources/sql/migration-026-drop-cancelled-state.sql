-- Migration 026: drop the cancelled state. Cancelling, declining or expiring a
-- reservation deletes its row, so no current code writes state = 'CANCELLED'
-- or cancelled_at: the CHECK constraints stop allowing that value and both
-- cancelled_at columns go.
--
-- NOT run at application startup: migrations are not startup logic. Run once,
-- by hand, against an existing database and AFTER deploying the new WAR (the
-- old one still maps cancelled_at, and hibernate.hbm2ddl.auto=validate would
-- refuse to start without it):
--   psql -d paw2026b02 -f migration-026-drop-cancelled-state.sql
-- Non-destructive: before touching anything it aborts, and the transaction
-- changes nothing, if a row is CANCELLED (migration-003 turned the old
-- 'cancelada' rows into those) or has a cancelled_at. Those rows are data
-- someone has to decide about, not something this script throws away.
-- Safe to run twice.

BEGIN;

DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM reservations WHERE state = 'CANCELLED')
            OR EXISTS (SELECT 1 FROM recurring_reservations WHERE state = 'CANCELLED') THEN
        RAISE EXCEPTION 'There are CANCELLED reservations: decide what to do with them before running this migration';
    END IF;

    IF EXISTS (SELECT 1 FROM information_schema.columns
               WHERE table_name = 'reservations' AND column_name = 'cancelled_at') THEN
        IF EXISTS (SELECT 1 FROM reservations WHERE cancelled_at IS NOT NULL) THEN
            RAISE EXCEPTION 'reservations.cancelled_at has values: decide what to do with them before running this migration';
        END IF;
        ALTER TABLE reservations DROP COLUMN cancelled_at;
    END IF;

    IF EXISTS (SELECT 1 FROM information_schema.columns
               WHERE table_name = 'recurring_reservations' AND column_name = 'cancelled_at') THEN
        IF EXISTS (SELECT 1 FROM recurring_reservations WHERE cancelled_at IS NOT NULL) THEN
            RAISE EXCEPTION 'recurring_reservations.cancelled_at has values: decide what to do with them before running this migration';
        END IF;
        ALTER TABLE recurring_reservations DROP COLUMN cancelled_at;
    END IF;
END $$;

-- Postgres names an unnamed column CHECK <table>_<column>_check, the same name
-- migration-003 gave the reservations one explicitly.
ALTER TABLE reservations DROP CONSTRAINT IF EXISTS reservations_state_check;
ALTER TABLE reservations ADD CONSTRAINT reservations_state_check
    CHECK (state IN ('PENDING', 'CONFIRMED'));

ALTER TABLE recurring_reservations DROP CONSTRAINT IF EXISTS recurring_reservations_state_check;
ALTER TABLE recurring_reservations ADD CONSTRAINT recurring_reservations_state_check
    CHECK (state IN ('PENDING', 'CONFIRMED'));

COMMIT;
