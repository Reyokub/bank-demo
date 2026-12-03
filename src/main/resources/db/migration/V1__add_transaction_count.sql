-- Manual step 1. Reconcile the counter before enabling the sequence allocator.
-- Safe when transaction_count already exists: only add it when absent.
SET @has_transaction_count = (
    SELECT COUNT(*)
    FROM information_schema.columns
    WHERE table_schema = DATABASE()
      AND table_name = 'account_profile'
      AND column_name = 'transaction_count'
);
SET @counter_ddl = IF(
    @has_transaction_count = 0,
    'ALTER TABLE account_profile ADD COLUMN transaction_count BIGINT NOT NULL DEFAULT 0',
    'SELECT 1'
);
PREPARE counter_stmt FROM @counter_ddl;
EXECUTE counter_stmt;
DEALLOCATE PREPARE counter_stmt;

-- Pause transaction writes while reconciling this count on a large database.
UPDATE account_profile AS account
LEFT JOIN (
    SELECT account_id, COUNT(*) AS transaction_rows
    FROM `transaction`
    GROUP BY account_id
) AS totals
    ON totals.account_id = account.transaction_id
SET account.transaction_count = COALESCE(totals.transaction_rows, 0);
