-- Back up the database before applying this migration.
-- The nullable unique index preserves existing transactions and makes transfer
-- retries unique by client-generated request ID.
ALTER TABLE transactions
    ADD COLUMN transfer_request_id VARCHAR(36) NULL;

CREATE UNIQUE INDEX uq_transactions_transfer_request_id
    ON transactions (transfer_request_id);
