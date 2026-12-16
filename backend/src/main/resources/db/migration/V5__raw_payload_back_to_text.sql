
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
