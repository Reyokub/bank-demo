-- Manual migration step 5. Run only after every V4 validation passes.
ALTER TABLE `transaction`
    MODIFY COLUMN account_sequence BIGINT NOT NULL;
