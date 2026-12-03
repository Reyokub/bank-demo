-- Manual migration step 4. All checks must pass before enforcing NOT NULL.

-- Must return 0.
SELECT COUNT(*) AS null_sequence_count
FROM `transaction`
WHERE account_sequence IS NULL;

-- Must return no rows.
SELECT account_id, account_sequence, COUNT(*) AS duplicate_count
FROM `transaction`
GROUP BY account_id, account_sequence
HAVING COUNT(*) > 1;

-- Must return no rows. Also confirms accounts without transactions have count 0.
SELECT account.transaction_id,
       account.transaction_count,
       COALESCE(tx.transaction_rows, 0) AS transaction_rows
FROM account_profile AS account
LEFT JOIN (
    SELECT account_id, COUNT(*) AS transaction_rows
    FROM `transaction`
    GROUP BY account_id
) AS tx
    ON tx.account_id = account.transaction_id
WHERE account.transaction_count <> COALESCE(tx.transaction_rows, 0);
