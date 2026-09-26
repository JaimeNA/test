-- Backfills class_records for CONFIRMED reservations whose class already
-- happened before this iteration shipped, so students don't lose the
-- ability to review a tutor just because their class predates class_records.
-- Run by hand against Postgres when deploying this iteration; never at
-- application startup (CLAUDE.md: data migrations are not startup logic),
-- and not exercised by the test suite (that starts from an empty schema).
INSERT INTO class_records (reservation_id, tutor_id, student_id, time_end)
SELECT r.reservation_id, r.tutor_id, r.student_id, r.time_end
FROM reservations r
WHERE r.state = 'CONFIRMED' AND r.time_end < now()
ON CONFLICT (reservation_id) DO NOTHING;
