-- raw_payload holds whatever a source sent, including when that is cut short.
--
-- jsonb refuses anything that is not valid JSON, and the service caps the
-- payload at 8,000 characters - which leaves a truncated document that jsonb
-- would reject. The rows most likely to be cut are the large ones, so the
-- failure would land exactly where the cap was meant to help.
--
-- text keeps the cap honest. Querying into the document is no great loss
-- either: a payload is cleared the moment its lead is decided, so the only
-- ones left are those still waiting.

-- Any index on the column has to go first. A GIN index is valid over jsonb
-- and has no operator class for text, so Postgres cannot rebuild it after
-- the change and refuses the change instead. The name is not assumed here:
-- whatever indexes exist on this column are found and dropped.
DO $$
DECLARE
    idx text;
BEGIN
    FOR idx IN
        SELECT i.relname
          FROM pg_index x
          JOIN pg_class i ON i.oid = x.indexrelid
          JOIN pg_class t ON t.oid = x.indrelid
          JOIN pg_attribute a ON a.attrelid = t.oid AND a.attnum = ANY (x.indkey)
         WHERE t.relname = 'intake_submissions'
           AND a.attname = 'raw_payload'
    LOOP
        EXECUTE format('DROP INDEX IF EXISTS %I', idx);
    END LOOP;
END $$;

ALTER TABLE intake_submissions
    ALTER COLUMN raw_payload TYPE text USING raw_payload::text;
