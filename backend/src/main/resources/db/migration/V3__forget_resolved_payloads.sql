-- A lead's own payload is kept only while it is still being worked out.
--
-- Once a submission has become a participant, been matched to one, or been
-- dismissed, everything of value is in its columns and what remains is a
-- second copy of someone's name, phone and email. This clears the ones
-- already settled; from here the service clears each row as it settles.

UPDATE intake_submissions
   SET raw_payload = NULL
 WHERE status IN ('CREATED', 'MATCHED', 'DISMISSED')
   AND raw_payload IS NOT NULL;
