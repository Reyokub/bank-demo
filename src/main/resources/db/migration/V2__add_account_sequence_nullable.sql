-- Manual step 2. Verify the existing composite unique index; do not alter it.
-- Expected: non_unique = 0 and indexed_columns = 'account_id,account_sequence'.
SELECT index_name,
       non_unique,
       GROUP_CONCAT(column_name ORDER BY seq_in_index) AS indexed_columns
FROM information_schema.statistics
WHERE table_schema = DATABASE()
  AND table_name = 'transaction'
  AND index_name = 'idx_account_sequence'
GROUP BY index_name, non_unique;
