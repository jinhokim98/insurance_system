CREATE TABLE customer (
    id BIGINT NOT NULL AUTO_INCREMENT,
    name VARCHAR(20) NOT NULL,
    birth_date DATE NOT NULL,
    gender VARCHAR(10) NOT NULL,
    license_issued_date DATE NOT NULL,
    PRIMARY KEY (id)
);

CREATE TABLE insurance_product (
    id BIGINT NOT NULL AUTO_INCREMENT,
    name VARCHAR(100) NOT NULL,
    description TEXT,
    coverage_limit BIGINT NOT NULL,
    premium BIGINT NOT NULL,
    coverage_period_days INT NOT NULL,
    PRIMARY KEY (id)
);

CREATE TABLE manager (
    id BIGINT NOT NULL AUTO_INCREMENT,
    department TEXT NOT NULL,
    title VARCHAR(30) NOT NULL,
    clearance_level VARCHAR(16) NOT NULL DEFAULT 'GRADE_3',
    CONSTRAINT chk_manager_clearance_level CHECK (clearance_level IN ('GRADE_1', 'GRADE_2', 'GRADE_3')),
    PRIMARY KEY (id)
);

CREATE TABLE insurance_contract (
    id BIGINT NOT NULL AUTO_INCREMENT,
    customer_id BIGINT NOT NULL,
    product_id BIGINT NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    coverage_starts_at DATETIME NOT NULL,
    coverage_ends_at DATETIME NOT NULL,
    vehicle_number VARCHAR(20) NOT NULL,
    coverage_limit BIGINT NOT NULL,
    premium BIGINT NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING_PAYMENT',
    PRIMARY KEY (id),
    FOREIGN KEY (customer_id) REFERENCES customer(id),
    FOREIGN KEY (product_id) REFERENCES insurance_product(id)
);

CREATE TABLE premium_ledger (
    id BIGINT NOT NULL AUTO_INCREMENT,
    contract_id BIGINT NOT NULL,
    amount BIGINT NOT NULL,
    payment_method VARCHAR(30) NOT NULL,
    paid_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE (contract_id),
    FOREIGN KEY (contract_id) REFERENCES insurance_contract(id)
);

CREATE TABLE receipt (
    id BIGINT NOT NULL AUTO_INCREMENT,
    contract_id BIGINT NOT NULL,
    manager_id BIGINT NULL,
    crash_time DATETIME NOT NULL,
    crash_place TEXT NOT NULL,
    crash_detail TEXT NOT NULL,
    bill_amount BIGINT NULL,
    receipt_status VARCHAR(20) NOT NULL DEFAULT 'RECEIVED',
    PRIMARY KEY (id),
    FOREIGN KEY (contract_id) REFERENCES insurance_contract(id),
    FOREIGN KEY (manager_id) REFERENCES manager(id),
    CHECK (receipt_status IN ('RECEIVED', 'REVIEW_START', 'APPROVED', 'REJECTED', 'PAYMENT_COMPLETED'))
);

CREATE TABLE claim_review (
    id BIGINT NOT NULL AUTO_INCREMENT,
    receipt_id BIGINT NOT NULL,
    manager_id BIGINT NOT NULL,
    decision VARCHAR(30) NOT NULL,
    approved_amount BIGINT NULL,
    reason TEXT NULL,
    reviewed_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    FOREIGN KEY (receipt_id) REFERENCES receipt(id),
    FOREIGN KEY (manager_id) REFERENCES manager(id)
);

CREATE TABLE payout (
    id BIGINT NOT NULL AUTO_INCREMENT,
    receipt_id BIGINT NOT NULL,
    amount BIGINT NOT NULL,
    paid_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE (receipt_id),
    FOREIGN KEY (receipt_id) REFERENCES receipt(id),
    CHECK (amount > 0)
);

CREATE TABLE ledger_entry (
    id BIGINT NOT NULL AUTO_INCREMENT,
    reference_type VARCHAR(30) NOT NULL,
    reference_id BIGINT NOT NULL,
    account VARCHAR(50) NOT NULL,
    entry_type VARCHAR(10) NOT NULL,
    amount BIGINT NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CHECK (entry_type IN ('DEBIT', 'CREDIT')),
    CHECK (amount > 0)
);
