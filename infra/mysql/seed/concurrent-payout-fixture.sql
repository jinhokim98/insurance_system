-- 동일 지급 요청 동시 실행 실험용 데이터
-- 실행할 때마다 새로운 customer / contract / receipt를 생성한다.
-- 승인 금액을 100만 원 이하로 두어 지급 결재 단계를 생략한다.

SET NAMES utf8mb4;

START TRANSACTION;

INSERT INTO customer (name, birth_date, gender, license_issued_date)
VALUES ('동시지급 검증 고객', '1990-05-10', 'MALE', '2010-03-01');
SET @customer_id = LAST_INSERT_ID();

INSERT INTO insurance_product (
    name, description, coverage_limit, premium, coverage_period_days
) VALUES (
    '안심 운전자 자동차보험',
    '동일 지급 요청 동시 실행 검증용 계약',
    50000000,
    120000,
    365
);
SET @product_id = LAST_INSERT_ID();

INSERT INTO manager (department, title)
VALUES ('자동차보상 실험팀', 'CLAIMS_ADJUSTER');
SET @manager_id = LAST_INSERT_ID();

INSERT INTO insurance_contract (
    customer_id,
    product_id,
    created_at,
    coverage_starts_at,
    coverage_ends_at,
    vehicle_number,
    coverage_limit,
    premium,
    status
) VALUES (
    @customer_id,
    @product_id,
    DATE_SUB(NOW(), INTERVAL 40 DAY),
    DATE_SUB(NOW(), INTERVAL 30 DAY),
    DATE_ADD(NOW(), INTERVAL 335 DAY),
    CONCAT('12가', LPAD(MOD(MICROSECOND(NOW(6)), 10000), 4, '0')),
    50000000,
    120000,
    'ACTIVE'
);
SET @contract_id = LAST_INSERT_ID();

INSERT INTO premium_ledger (contract_id, amount, payment_method, paid_at)
VALUES (@contract_id, 120000, 'BANK_TRANSFER', DATE_SUB(NOW(), INTERVAL 30 DAY));
SET @premium_ledger_id = LAST_INSERT_ID();

INSERT INTO ledger_entry (
    reference_type, reference_id, account, entry_type, amount, created_at
) VALUES
    ('PREMIUM_PAYMENT', @premium_ledger_id, 'CASH', 'DEBIT', 120000, DATE_SUB(NOW(), INTERVAL 30 DAY)),
    ('PREMIUM_PAYMENT', @premium_ledger_id, 'PREMIUM_REVENUE', 'CREDIT', 120000, DATE_SUB(NOW(), INTERVAL 30 DAY));

INSERT INTO receipt (
    contract_id,
    manager_id,
    crash_time,
    crash_place,
    crash_detail,
    bill_amount,
    receipt_status
) VALUES (
    @contract_id,
    @manager_id,
    DATE_SUB(NOW(), INTERVAL 5 DAY),
    '서울 강남구',
    '동일 지급 요청 동시 실행 검증',
    900000,
    'APPROVED'
);
SET @receipt_id = LAST_INSERT_ID();

INSERT INTO claim_review (
    receipt_id, manager_id, decision, approved_amount, reason, reviewed_at
) VALUES (
    @receipt_id,
    @manager_id,
    'APPROVED',
    900000,
    '동시 지급 요청 실험을 위한 승인',
    DATE_SUB(NOW(), INTERVAL 1 DAY)
);

COMMIT;

SELECT
    @manager_id AS manager_id,
    @receipt_id AS receipt_id,
    900000 AS approved_amount;
