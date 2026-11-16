USE insurance_system;

CREATE TABLE receipt (
   id BIGINT NOT NULL AUTO_INCREMENT,
   contract_id BIGINT NOT NULL,
   crash_time DATETIME NOT NULL,
   crash_place TEXT NOT NULL,
   crash_detail TEXT NOT NULL,
   bill_amount BIGINT,
   PRIMARY KEY (id),
   FOREIGN KEY (contract_id) REFERENCES insurance_contract(id) ON DELETE RESTRICT,
   CONSTRAINT chk_receipt_bill_amount CHECK (bill_amount IS NULL OR bill_amount >= 0)
);

ALTER TABLE receipt
ADD COLUMN receipt_status VARCHAR(20)
NOT NULL DEFAULT 'RECEIVED';

ALTER TABLE receipt
ADD CONSTRAINT chk_receipt_status
CHECK (receipt_status IN ('RECEIVED', 'REVIEW_START', 'APPROVED', 'REJECTED', 'PAYMENT_COMPLETED'));
