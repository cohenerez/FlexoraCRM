-- A lead is written down the moment it arrives and filled in afterwards, so
-- a slow or failing source costs a retry instead of the lead. These columns
-- are the retry's memory.

ALTER TABLE intake_submissions
    ADD COLUMN attempts        INTEGER      NOT NULL DEFAULT 0,
    ADD COLUMN last_attempt_at TIMESTAMP(6),
    ADD COLUMN last_error      VARCHAR(500);

-- The sweep asks for one status, least-tried first, so a single lead that
-- keeps failing cannot starve the ones behind it.
CREATE INDEX ix_intake_pending ON intake_submissions (status, attempts, received_at);
