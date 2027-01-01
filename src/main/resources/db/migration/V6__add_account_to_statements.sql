ALTER TABLE statements
    ADD COLUMN account_id BIGINT;

ALTER TABLE statements
    ADD CONSTRAINT fk_statements_account
        FOREIGN KEY (account_id)
            REFERENCES financial_accounts(id);

CREATE INDEX idx_statements_account
    ON statements(account_id);