-- Manual migration step 3. Preserve the existing per-account history order.
-- Pause writes. Clear old/partial values first to avoid transient unique-key
-- collisions while assigning the new row numbers under the existing index.
UPDATE `transaction`
SET account_sequence = NULL;

UPDATE `transaction` AS tx
JOIN (
    SELECT transaction_id,
           ROW_NUMBER() OVER (
               PARTITION BY account_id
               ORDER BY `timestamp` ASC, transaction_id ASC
           ) AS sequence_number
    FROM `transaction`
) AS ranked
    ON ranked.transaction_id = tx.transaction_id
SET tx.account_sequence = ranked.sequence_number;
