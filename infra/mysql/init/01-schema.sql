-- Docker MySQL이 빈 데이터 볼륨으로 처음 실행될 때 만드는 현재 기준 스키마.

CREATE TABLE customer (
    id BIGINT NOT NULL AUTO_INCREMENT,
    name VARCHAR(20) NOT NULL,
    birth_date DATE NOT NULL,
    gender VARCHAR(10) NOT NULL,
    license_issued_date DATE NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT chk_customer_gender CHECK (gender IN ('MALE', 'FEMALE'))
);

CREATE TABLE insurance_product (
    id BIGINT NOT NULL AUTO_INCREMENT,
    name VARCHAR(100) NOT NULL,
    description TEXT NULL,
    coverage_limit BIGINT NOT NULL,
    premium BIGINT NOT NULL,
    coverage_period_days INT NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT chk_product_coverage_limit CHECK (coverage_limit > 0),
    CONSTRAINT chk_product_premium CHECK (premium > 0),
    CONSTRAINT chk_product_coverage_period CHECK (coverage_period_days > 0)
);

CREATE TABLE manager (
    id BIGINT NOT NULL AUTO_INCREMENT,
    department TEXT NOT NULL,
    title VARCHAR(30) NOT NULL,
    clearance_level VARCHAR(16) NOT NULL DEFAULT 'GRADE_3',
    CONSTRAINT chk_manager_clearance_level CHECK (clearance_level IN ('GRADE_1', 'GRADE_2', 'GRADE_3')),
    PRIMARY KEY (id),
    CONSTRAINT chk_manager_title CHECK (title IN (
        'UNASSIGNED', 'CLAIMS_ADJUSTER', 'CLAIMS_TEAM_LEADER',
        'CLAIMS_MANAGER', 'PAYOUT_AUTHORIZER', 'COMPLIANCE_AUDITOR', 'SYSTEM_ADMIN'
    ))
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
    CONSTRAINT fk_contract_customer FOREIGN KEY (customer_id) REFERENCES customer(id) ON DELETE RESTRICT,
    CONSTRAINT fk_contract_product FOREIGN KEY (product_id) REFERENCES insurance_product(id) ON DELETE RESTRICT,
    CONSTRAINT chk_contract_status CHECK (status IN ('PENDING_PAYMENT', 'ACTIVE')),
    CONSTRAINT chk_contract_period CHECK (coverage_ends_at > coverage_starts_at),
    CONSTRAINT chk_contract_coverage_limit CHECK (coverage_limit > 0),
    CONSTRAINT chk_contract_premium CHECK (premium > 0)
);

CREATE TABLE premium_ledger (
    id BIGINT NOT NULL AUTO_INCREMENT,
    contract_id BIGINT NOT NULL,
    amount BIGINT NOT NULL,
    payment_method VARCHAR(30) NOT NULL,
    paid_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT uk_premium_ledger_contract UNIQUE (contract_id),
    CONSTRAINT fk_premium_ledger_contract FOREIGN KEY (contract_id) REFERENCES insurance_contract(id) ON DELETE RESTRICT,
    CONSTRAINT chk_premium_ledger_amount CHECK (amount > 0)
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
    CONSTRAINT fk_receipt_contract FOREIGN KEY (contract_id) REFERENCES insurance_contract(id) ON DELETE RESTRICT,
    CONSTRAINT fk_receipt_manager FOREIGN KEY (manager_id) REFERENCES manager(id) ON DELETE RESTRICT,
    CONSTRAINT chk_receipt_bill_amount CHECK (bill_amount IS NULL OR bill_amount >= 0),
    CONSTRAINT chk_receipt_status CHECK (receipt_status IN ('RECEIVED', 'REVIEW_START', 'APPROVED', 'REJECTED', 'PAYMENT_COMPLETED'))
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
    CONSTRAINT fk_claim_review_receipt FOREIGN KEY (receipt_id) REFERENCES receipt(id) ON DELETE RESTRICT,
    CONSTRAINT fk_claim_review_manager FOREIGN KEY (manager_id) REFERENCES manager(id) ON DELETE RESTRICT
);

CREATE TABLE payout (
    id BIGINT NOT NULL AUTO_INCREMENT,
    receipt_id BIGINT NOT NULL,
    amount BIGINT NOT NULL,
    paid_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT uk_payout_receipt UNIQUE (receipt_id),
    CONSTRAINT fk_payout_receipt FOREIGN KEY (receipt_id) REFERENCES receipt(id) ON DELETE RESTRICT,
    CONSTRAINT chk_payout_amount CHECK (amount > 0)
);

CREATE TABLE approval_request (
    id BIGINT NOT NULL AUTO_INCREMENT,
    receipt_id BIGINT NOT NULL,
    requested_by_manager_id BIGINT NOT NULL,
    approval_type VARCHAR(30) NOT NULL,
    amount BIGINT NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    completed_at DATETIME NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_approval_request_receipt_type UNIQUE (receipt_id, approval_type),
    CONSTRAINT fk_approval_request_receipt FOREIGN KEY (receipt_id) REFERENCES receipt(id) ON DELETE RESTRICT,
    CONSTRAINT fk_approval_request_manager FOREIGN KEY (requested_by_manager_id) REFERENCES manager(id) ON DELETE RESTRICT,
    CONSTRAINT chk_approval_request_type CHECK (approval_type IN ('PAYOUT')),
    CONSTRAINT chk_approval_request_status CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED', 'CANCELLED')),
    CONSTRAINT chk_approval_request_amount CHECK (amount > 0),
    INDEX idx_approval_request_status (status),
    INDEX idx_approval_request_manager (requested_by_manager_id)
);

CREATE TABLE approval_line (
    id BIGINT NOT NULL AUTO_INCREMENT,
    approval_request_id BIGINT NOT NULL,
    manager_id BIGINT NOT NULL,
    step_order INT NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    comment TEXT NULL,
    processed_at DATETIME NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_approval_line_request_step UNIQUE (approval_request_id, step_order),
    CONSTRAINT fk_approval_line_request FOREIGN KEY (approval_request_id) REFERENCES approval_request(id) ON DELETE RESTRICT,
    CONSTRAINT fk_approval_line_manager FOREIGN KEY (manager_id) REFERENCES manager(id) ON DELETE RESTRICT,
    CONSTRAINT chk_approval_line_status CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED')),
    CONSTRAINT chk_approval_line_step_order CHECK (step_order > 0),
    INDEX idx_approval_line_manager_status (manager_id, status),
    INDEX idx_approval_line_request (approval_request_id)
);

-- reference_type + reference_id는 payout 또는 premium_ledger를 논리적으로 가리킨다. FK는 두지 않는다.
CREATE TABLE ledger_entry (
    id BIGINT NOT NULL AUTO_INCREMENT,
    reference_type VARCHAR(30) NOT NULL,
    reference_id BIGINT NOT NULL,
    account VARCHAR(50) NOT NULL,
    entry_type VARCHAR(10) NOT NULL,
    amount BIGINT NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT chk_ledger_entry_type CHECK (entry_type IN ('DEBIT', 'CREDIT')),
    CONSTRAINT chk_ledger_amount CHECK (amount > 0),
    INDEX idx_ledger_reference (reference_type, reference_id),
    INDEX idx_ledger_created_at (created_at),
    INDEX idx_ledger_account_created_at (account, created_at)
);

CREATE TABLE daily_closing (
    id BIGINT NOT NULL AUTO_INCREMENT,
    business_date DATE NOT NULL,
    debit_total BIGINT NOT NULL,
    credit_total BIGINT NOT NULL,
    mismatch_count INT NOT NULL,
    status VARCHAR(20) NOT NULL,
    started_at DATETIME NOT NULL,
    completed_at DATETIME NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_daily_closing_business_date UNIQUE (business_date)
);
