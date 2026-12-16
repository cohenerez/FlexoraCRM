

ALTER TABLE intake_submissions
    ADD COLUMN attempts        INTEGER      NOT NULL DEFAULT 0,
    ADD COLUMN last_attempt_at TIMESTAMP(6),
    ADD COLUMN last_error      VARCHAR(500);


CREATE INDEX ix_intake_pending ON intake_submissions (status, attempts, received_at);
