-- Run manually after reviewing against the target database. This file is not
-- executed automatically by the application.
ALTER TABLE account_profile
    ADD COLUMN transaction_count BIGINT NOT NULL DEFAULT 0;

UPDATE account_profile AS account
LEFT JOIN (
    SELECT account_id, COUNT(*) AS transaction_count
    FROM `transaction`
    GROUP BY account_id
) AS transaction_totals
    ON transaction_totals.account_id = account.transaction_id
SET account.transaction_count = COALESCE(transaction_totals.transaction_count, 0);
