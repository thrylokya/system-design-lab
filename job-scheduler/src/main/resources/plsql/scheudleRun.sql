INSERT INTO run_details (
    run_id, status, job_id, created_date, lastmodified_date
)
SELECT NEXT VALUE FOR run_details_id_seq,
       'CREATED', changed.job_id, ?, ?
FROM FINAL TABLE (
    UPDATE job
    SET next_run = ?, lastmodified_date = ?
    WHERE job_id = ? AND next_run = ?
      AND CAST(? AS TIMESTAMP(6)) > next_run
) AS changed
