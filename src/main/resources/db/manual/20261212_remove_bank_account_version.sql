-- Back up the database before applying this migration.
-- BankAccount no longer maps or uses optimistic version locking.
ALTER TABLE bank_accounts DROP COLUMN version;
