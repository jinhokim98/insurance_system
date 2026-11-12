USE insurance_system;

CREATE TABLE payout (
    id BIGINT NOT NULL AUTO_INCREMENT,
    receipt_id BIGINT NOT NULL,
    amount BIGINT NOT NULL,
    paid_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,

    PRIMARY KEY (id),
    CONSTRAINT uk_payout_receipt UNIQUE (receipt_id),
    CONSTRAINT fk_payout_receipt
        FOREIGN KEY (receipt_id) REFERENCES receipt(id) ON DELETE RESTRICT,
    CONSTRAINT chk_payout_amount CHECK (amount > 0)
);

CREATE TABLE ledger_entry (
    id BIGINT NOT NULL AUTO_INCREMENT,
    reference_type VARCHAR(30) NOT NULL,
    reference_id BIGINT NOT NULL,
    debit_account VARCHAR(50) NOT NULL,
    credit_account VARCHAR(50) NOT NULL,
    amount BIGINT NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,

    PRIMARY KEY (id),
    CONSTRAINT chk_ledger_amount CHECK (amount > 0)
);
