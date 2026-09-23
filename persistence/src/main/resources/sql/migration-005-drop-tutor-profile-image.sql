-- Migration 005: a user has one profile photo, not one per role. The photo
-- now lives only in users.profile_image_id (H7.1); this drops the second
-- copy tutor_profiles used to carry.
--
-- NOT run at application startup: migrations are not startup logic. Run
-- once, by hand, against an existing database, after migration-004:
--   psql -d paw2026b02 -f migration-005-drop-tutor-profile-image.sql
-- Non-destructive: before dropping the column it repeats migration-004's
-- copy, so a tutor photo that was never folded into users (a database that
-- skipped 004, or a tutor who uploaded one after it ran) is kept as the
-- user's photo instead of disappearing with the column. A user who already
-- has their own photo keeps it. On an empty database it is not needed:
-- schema.sql no longer creates the column.

UPDATE users u
SET profile_image_id = tp.profile_image_id
FROM tutor_profiles tp
WHERE tp.tutor_id = u.user_id
  AND tp.profile_image_id IS NOT NULL
  AND u.profile_image_id IS NULL;

ALTER TABLE tutor_profiles DROP COLUMN IF EXISTS profile_image_id;
