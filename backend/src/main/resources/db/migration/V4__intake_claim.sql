

ALTER TABLE intake_submissions
    ADD COLUMN claimed_at TIMESTAMP(6);


DROP INDEX IF EXISTS ix_intake_pending;
CREATE INDEX ix_intake_claimable
    ON intake_submissions (status, claimed_at, attempts, received_at);
