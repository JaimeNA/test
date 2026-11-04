-- Migration 020: Add review reports
--
-- NOT run at application startup: migrations are not startup logic. Run
-- once, by hand, against an existing database and BEFORE deploying the new
-- WAR (hibernate.hbm2ddl.auto=validate refuses to start without the column):
--   psql -d paw2026b02 -f migration-020-notifications.sql
-- Non-destructive: it adds a column and fills it, it never removes data.

CREATE TABLE IF NOT EXISTS review_reports (
	review_report_id BIGSERIAL PRIMARY KEY,
	review_id BIGINT NOT NULL,
	reporter_user_id BIGINT NOT NULL,
	created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
	FOREIGN KEY(review_id) REFERENCES reviews(review_id) ON UPDATE CASCADE ON DELETE CASCADE,
	FOREIGN KEY(reporter_user_id) REFERENCES users(user_id) ON UPDATE CASCADE ON DELETE CASCADE
);
