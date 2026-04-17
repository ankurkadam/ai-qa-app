ALTER TABLE transcripts
    ADD COLUMN full_text TEXT;

ALTER TABLE transcript_segments
    ADD COLUMN start_time DOUBLE PRECISION,
    ADD COLUMN end_time DOUBLE PRECISION;

UPDATE transcript_segments
SET start_time = (start_ms::double precision / 1000.0)
WHERE start_ms IS NOT NULL;

UPDATE transcript_segments
SET end_time = (end_ms::double precision / 1000.0)
WHERE end_ms IS NOT NULL;

ALTER TABLE transcript_segments
    DROP COLUMN start_ms,
    DROP COLUMN end_ms;
