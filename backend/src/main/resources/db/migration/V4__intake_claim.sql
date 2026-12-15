-- A claim, so more than one instance can drain the queue safely.
--
-- claimed_at is the visibility timeout: a row taken by a worker that then
-- died is not stuck, it simply becomes available again once its claim is
-- older than the timeout. This is what a broker does with a message that was
-- never acknowledged, kept in the row instead.

ALTER TABLE intake_submissions
    ADD COLUMN claimed_at TIMESTAMP(6);

-- The claim query asks for PENDING_FETCH, or IN_FLIGHT claimed long enough
-- ago, least-tried first.
DROP INDEX IF EXISTS ix_intake_pending;
CREATE INDEX ix_intake_claimable
    ON intake_submissions (status, claimed_at, attempts, received_at);
