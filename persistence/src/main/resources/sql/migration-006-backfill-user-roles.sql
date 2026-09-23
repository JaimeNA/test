-- Migration 006: users created before user_roles existed have no role rows.
-- Registration now grants ROLE_STUDENT and creating a tutor profile grants
-- ROLE_TUTOR, but neither ran for those older accounts. Without the rows, a
-- migrated tutor sees "Become a tutor" in the navbar (hasRole('ROLE_TUTOR')
-- is false) and is locked out of every tutor-only endpoint, even though
-- their tutor_profiles row is there.
--
-- NOT run at application startup: migrations are not startup logic. Run
-- once, by hand, against an existing database, after schema.sql has seeded
-- the roles catalog:
--   psql -d paw -f migration-006-backfill-user-roles.sql
-- Idempotent and non-destructive: it only inserts missing (user, role)
-- pairs and never removes any. Affected users must log in again (or wait
-- for their session to be refreshed) for the new authorities to apply.

INSERT INTO user_roles (user_id, role_id)
SELECT u.user_id, r.role_id
FROM users u
CROSS JOIN roles r
WHERE r.role_name = 'ROLE_STUDENT'
ON CONFLICT (user_id, role_id) DO NOTHING;

INSERT INTO user_roles (user_id, role_id)
SELECT tp.tutor_id, r.role_id
FROM tutor_profiles tp
CROSS JOIN roles r
WHERE r.role_name = 'ROLE_TUTOR'
ON CONFLICT (user_id, role_id) DO NOTHING;
