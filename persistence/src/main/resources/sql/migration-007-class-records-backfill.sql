-- Backfills class_records for every CONFIRMED reservation that predates this
-- iteration, whether its class already happened or is still upcoming, so
-- students don't lose the ability to review a tutor just because their
-- class predates class_records. Review eligibility is gated elsewhere (by
-- time_end <= now() at query time in hasCompletedClass), so a row for a
-- still-upcoming class is harmless.
-- Run by hand against Postgres when deploying this iteration; never at
-- application startup (AGENTS.md: data migrations are not startup logic),
-- and not exercised by the test suite (that starts from an empty schema).
INSERT INTO class_records (reservation_id, tutor_id, student_id, time_end)
SELECT r.reservation_id, r.tutor_id, r.student_id, r.time_end
FROM reservations r
WHERE r.state = 'CONFIRMED'
ON CONFLICT (reservation_id) DO NOTHING;
