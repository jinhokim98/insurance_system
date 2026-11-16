USE insurance_system;

-- 보험금 지급 결재 요청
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

    CONSTRAINT uk_approval_request_receipt_type
        UNIQUE (receipt_id, approval_type),

    CONSTRAINT fk_approval_request_receipt
        FOREIGN KEY (receipt_id) REFERENCES receipt(id)
        ON DELETE RESTRICT,

    CONSTRAINT fk_approval_request_manager
        FOREIGN KEY (requested_by_manager_id) REFERENCES manager(id)
        ON DELETE RESTRICT,

    CONSTRAINT chk_approval_request_type
        CHECK (approval_type IN ('PAYOUT')),

    CONSTRAINT chk_approval_request_status
        CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED', 'CANCELLED')),

    CONSTRAINT chk_approval_request_amount
        CHECK (amount > 0),

    INDEX idx_approval_request_status (status),
    INDEX idx_approval_request_manager (requested_by_manager_id)
);

-- 결재 요청의 단계별 결재선
CREATE TABLE approval_line (
    id BIGINT NOT NULL AUTO_INCREMENT,
    approval_request_id BIGINT NOT NULL,
    manager_id BIGINT NOT NULL,
    step_order INT NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    comment TEXT NULL,
    processed_at DATETIME NULL,

    PRIMARY KEY (id),

    CONSTRAINT uk_approval_line_request_step
        UNIQUE (approval_request_id, step_order),

    CONSTRAINT fk_approval_line_request
        FOREIGN KEY (approval_request_id) REFERENCES approval_request(id)
        ON DELETE RESTRICT,

    CONSTRAINT fk_approval_line_manager
        FOREIGN KEY (manager_id) REFERENCES manager(id)
        ON DELETE RESTRICT,

    CONSTRAINT chk_approval_line_status
        CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED')),

    CONSTRAINT chk_approval_line_step_order
        CHECK (step_order > 0),

    INDEX idx_approval_line_manager_status (manager_id, status),
    INDEX idx_approval_line_request (approval_request_id)
);
