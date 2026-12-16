

UPDATE intake_submissions
   SET raw_payload = NULL
 WHERE status IN ('CREATED', 'MATCHED', 'DISMISSED')
   AND raw_payload IS NOT NULL;
