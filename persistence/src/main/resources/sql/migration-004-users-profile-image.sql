-- Migration 004: copy each tutor's existing profile photo into the shared
-- users.profile_image_id (H7.1), now that every user - not just a tutor -
-- has that column. tutor_profiles.profile_image_id is left untouched: it
-- keeps its own copy, nothing here deletes or renames it.
--
-- NOT run at application startup: migrations are not startup logic. Run
-- once, by hand, against an existing database:
--   psql -d paw2026b02 -f migration-004-users-profile-image.sql
-- Idempotent and non-destructive: only fills users.profile_image_id where it
-- is still null, so a second run changes nothing, and it never overwrites a
-- value a user already set for themselves after this migration ran. On an
-- empty database it is not needed: there are no tutor profiles yet to copy.

UPDATE users u
SET profile_image_id = tp.profile_image_id
FROM tutor_profiles tp
WHERE tp.tutor_id = u.user_id
  AND tp.profile_image_id IS NOT NULL
  AND u.profile_image_id IS NULL;
