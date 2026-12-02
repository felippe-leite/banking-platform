CREATE TABLE banking_transaction (
    id UUID PRIMARY KEY,
    type VARCHAR(10) NOT NULL,
    idempotency_key VARCHAR(128) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT uk_banking_transaction_idempotency UNIQUE (idempotency_key),
    CONSTRAINT ck_banking_transaction_type
        CHECK (type IN ('DEPOSIT', 'WITHDRAWAL', 'TRANSFER'))
);

CREATE TABLE ledger_entry (
    id BIGSERIAL PRIMARY KEY,
    transaction_id UUID NOT NULL,
    account_id UUID,
    direction VARCHAR(6) NOT NULL,
    amount NUMERIC NOT NULL,
    CONSTRAINT fk_ledger_transaction FOREIGN KEY (transaction_id)
        REFERENCES banking_transaction (id),
    CONSTRAINT fk_ledger_account FOREIGN KEY (account_id)
        REFERENCES account (id),
    CONSTRAINT ck_ledger_direction CHECK (direction IN ('DEBIT', 'CREDIT')),
    CONSTRAINT ck_ledger_amount CHECK (
        amount > 0 AND amount = round(amount, 2)
    )
);

CREATE INDEX ix_banking_transaction_created_at
    ON banking_transaction (created_at);
CREATE INDEX ix_ledger_entry_account_id
    ON ledger_entry (account_id);
