CREATE TABLE IF NOT EXISTS customer_access_audit (
    id BIGINT NOT NULL AUTO_INCREMENT,
    occurred_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    actor_username VARCHAR(100) NOT NULL,
    action VARCHAR(40) NOT NULL,
    outcome VARCHAR(16) NOT NULL,
    target_customer_id BIGINT NULL,
    request_id VARCHAR(64) NOT NULL,
    reason VARCHAR(40) NULL,
    PRIMARY KEY (id),
    INDEX idx_customer_access_audit_request_id (request_id),
    INDEX idx_customer_access_audit_occurred_at (occurred_at, id)
);
