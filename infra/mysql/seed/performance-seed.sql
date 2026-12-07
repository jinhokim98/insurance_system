-- 성능 실험용 보험 데이터 생성 스크립트
-- 실행 전 performance-reset.sql로 업무 데이터를 초기화해야 한다.
-- 기본: 계약 500,000건 / 원장 약 1,000,000건 / 50,000건 단위 커밋
-- 테스트: 같은 MySQL 세션에서 SET @seed_count = 10000; 후 이 파일을 SOURCE 한다.

USE insurance_system;

SET NAMES utf8mb4;
SET @seed_count = COALESCE(@seed_count, 500000);
SET @seed_batch_size = LEAST(COALESCE(@seed_batch_size, 50000), @seed_count);
SET @seed_base_at = COALESCE(@seed_base_at, TIMESTAMP('2026-12-07 12:00:00'));

DROP PROCEDURE IF EXISTS validate_performance_seed;

DELIMITER //

CREATE PROCEDURE validate_performance_seed()
BEGIN
    IF @seed_count < 1 OR @seed_count > 1000000 THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'seed_count는 1 이상 1,000,000 이하여야 합니다.';
    END IF;

    IF @seed_batch_size < 1000 OR @seed_batch_size > @seed_count THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'seed_batch_size는 1,000 이상 seed_count 이하여야 합니다.';
    END IF;
END //

DELIMITER ;

CALL validate_performance_seed();
DROP PROCEDURE validate_performance_seed;

-- 0 ~ 999,999 순번을 교차 조인으로 만들고, 필요한 범위만 사용한다.
DROP TEMPORARY TABLE IF EXISTS performance_seed_sequence;

CREATE TEMPORARY TABLE performance_seed_sequence (
    seq INT NOT NULL,
    PRIMARY KEY (seq)
) ENGINE=InnoDB;

INSERT INTO performance_seed_sequence (seq)
SELECT numbers.n + 1
FROM (
    SELECT
        ones.n
        + tens.n * 10
        + hundreds.n * 100
        + thousands.n * 1000
        + ten_thousands.n * 10000
        + hundred_thousands.n * 100000 AS n
    FROM (SELECT 0 AS n UNION ALL SELECT 1 UNION ALL SELECT 2 UNION ALL SELECT 3 UNION ALL SELECT 4
          UNION ALL SELECT 5 UNION ALL SELECT 6 UNION ALL SELECT 7 UNION ALL SELECT 8 UNION ALL SELECT 9) ones
    CROSS JOIN (SELECT 0 AS n UNION ALL SELECT 1 UNION ALL SELECT 2 UNION ALL SELECT 3 UNION ALL SELECT 4
                UNION ALL SELECT 5 UNION ALL SELECT 6 UNION ALL SELECT 7 UNION ALL SELECT 8 UNION ALL SELECT 9) tens
    CROSS JOIN (SELECT 0 AS n UNION ALL SELECT 1 UNION ALL SELECT 2 UNION ALL SELECT 3 UNION ALL SELECT 4
                UNION ALL SELECT 5 UNION ALL SELECT 6 UNION ALL SELECT 7 UNION ALL SELECT 8 UNION ALL SELECT 9) hundreds
    CROSS JOIN (SELECT 0 AS n UNION ALL SELECT 1 UNION ALL SELECT 2 UNION ALL SELECT 3 UNION ALL SELECT 4
                UNION ALL SELECT 5 UNION ALL SELECT 6 UNION ALL SELECT 7 UNION ALL SELECT 8 UNION ALL SELECT 9) thousands
    CROSS JOIN (SELECT 0 AS n UNION ALL SELECT 1 UNION ALL SELECT 2 UNION ALL SELECT 3 UNION ALL SELECT 4
                UNION ALL SELECT 5 UNION ALL SELECT 6 UNION ALL SELECT 7 UNION ALL SELECT 8 UNION ALL SELECT 9) ten_thousands
    CROSS JOIN (SELECT 0 AS n UNION ALL SELECT 1 UNION ALL SELECT 2 UNION ALL SELECT 3 UNION ALL SELECT 4
                UNION ALL SELECT 5 UNION ALL SELECT 6 UNION ALL SELECT 7 UNION ALL SELECT 8 UNION ALL SELECT 9) hundred_thousands
) numbers
WHERE numbers.n < @seed_count;

-- 손해율 집계에서 상품별 데이터 쏠림을 확인할 수 있도록 12개 상품을 만든다.
INSERT INTO insurance_product (id, name, description, coverage_limit, premium, coverage_period_days) VALUES
    (1, '든든 운전자 표준보험', '기본 보장을 제공하는 표준형 자동차보험', 30000000, 78000, 365),
    (2, '안심 운전자 종합보험', '대인과 대물 보장을 확대한 자동차보험', 50000000, 112000, 365),
    (3, '스마트 마일리지 보험', '주행 거리 혜택을 반영한 자동차보험', 50000000, 96000, 365),
    (4, '프리미엄 드라이브 보험', '높은 보장 한도의 프리미엄 자동차보험', 100000000, 185000, 365),
    (5, '가족 안심 자동차보험', '가족 운전자 보장을 고려한 자동차보험', 70000000, 143000, 365),
    (6, '장기 운전자 자동차보험', '2년 보장 기간을 제공하는 자동차보험', 80000000, 210000, 730),
    (7, '초보 운전자 안전보험', '초보 운전자를 위한 기본 보장 상품', 25000000, 69000, 365),
    (8, '법인 차량 관리보험', '법인 업무 차량을 위한 자동차보험', 120000000, 260000, 365),
    (9, '전기차 특화 자동차보험', '전기차 배터리와 충전 사고 보장 상품', 90000000, 175000, 365),
    (10, '주말 레저 자동차보험', '주말 운전자와 레저 활동 보장 상품', 40000000, 89000, 365),
    (11, '고보장 플래티넘 보험', '고액 사고 보장을 위한 자동차보험', 150000000, 320000, 365),
    (12, '세컨드카 절약보험', '낮은 운행 빈도를 고려한 자동차보험', 20000000, 57000, 365);

-- 보상 담당자 24명, 팀장 4명, 부서장 2명.
INSERT INTO manager (id, department, title)
SELECT seq, CONCAT('자동차보상', 1 + MOD(seq - 1, 4), '팀'), 'CLAIMS_ADJUSTER'
FROM performance_seed_sequence
WHERE seq <= 24;

INSERT INTO manager (id, department, title) VALUES
    (25, '자동차보상1팀', 'CLAIMS_TEAM_LEADER'),
    (26, '자동차보상2팀', 'CLAIMS_TEAM_LEADER'),
    (27, '자동차보상3팀', 'CLAIMS_TEAM_LEADER'),
    (28, '자동차보상4팀', 'CLAIMS_TEAM_LEADER'),
    (29, '자동차보상부', 'CLAIMS_MANAGER'),
    (30, '자동차보상부', 'CLAIMS_MANAGER');

-- 날짜·상태·상품·금액 분포를 한 번 계산해 이후 테이블 생성에 재사용한다.
DROP TEMPORARY TABLE IF EXISTS performance_seed_source;

CREATE TEMPORARY TABLE performance_seed_source (
    seq INT NOT NULL,
    product_id BIGINT NOT NULL,
    manager_id BIGINT NOT NULL,
    coverage_limit BIGINT NOT NULL,
    premium BIGINT NOT NULL,
    coverage_period_days INT NOT NULL,
    contract_status VARCHAR(20) NOT NULL,
    receipt_status VARCHAR(20) NOT NULL,
    event_at DATETIME NOT NULL,
    bill_amount BIGINT NOT NULL,
    approved_amount BIGINT NOT NULL,
    PRIMARY KEY (seq)
) ENGINE=InnoDB;

INSERT INTO performance_seed_source (
    seq, product_id, manager_id, coverage_limit, premium, coverage_period_days,
    contract_status, receipt_status, event_at, bill_amount, approved_amount
)
SELECT
    src.seq,
    src.product_id,
    1 + MOD(src.seq - 1, 24),
    ip.coverage_limit,
    ip.premium,
    ip.coverage_period_days,
    IF(MOD(src.seq, 10) < 8, 'ACTIVE', 'PENDING_PAYMENT'),
    CASE MOD(src.seq, 8)
        WHEN 0 THEN 'PAYMENT_COMPLETED'
        WHEN 1 THEN 'PAYMENT_COMPLETED'
        WHEN 2 THEN 'APPROVED'
        WHEN 3 THEN 'APPROVED'
        WHEN 4 THEN 'REVIEW_START'
        WHEN 5 THEN 'REJECTED'
        ELSE 'RECEIVED'
    END,
    DATE_SUB(
        @seed_base_at,
        INTERVAL CASE
            WHEN MOD(src.seq, 100) < 60 THEN MOD(src.seq * 17, 90)
            ELSE 90 + MOD(src.seq * 29, 640)
        END DAY
    ),
    300000 + MOD(src.seq * 130003, 14700000),
    GREATEST(100000, 300000 + MOD(src.seq * 130003, 14700000) - MOD(src.seq, 4) * 100000)
FROM (
    SELECT
        seq,
        CASE
            WHEN MOD(seq, 100) < 35 THEN 1
            WHEN MOD(seq, 100) < 60 THEN 2
            WHEN MOD(seq, 100) < 70 THEN 3
            WHEN MOD(seq, 100) < 78 THEN 4
            WHEN MOD(seq, 100) < 84 THEN 5
            WHEN MOD(seq, 100) < 89 THEN 6
            WHEN MOD(seq, 100) < 92 THEN 7
            WHEN MOD(seq, 100) < 95 THEN 8
            WHEN MOD(seq, 100) < 97 THEN 9
            WHEN MOD(seq, 100) < 98 THEN 10
            WHEN MOD(seq, 100) < 99 THEN 11
            ELSE 12
        END AS product_id
    FROM performance_seed_sequence
) src
JOIN insurance_product ip ON ip.id = src.product_id;

DROP PROCEDURE IF EXISTS create_performance_seed_batches;

DELIMITER //

CREATE PROCEDURE create_performance_seed_batches(IN p_seed_count INT, IN p_batch_size INT)
BEGIN
    DECLARE v_start INT DEFAULT 1;
    DECLARE v_end INT;
    DECLARE v_payout_ledger_offset BIGINT;

    SET v_payout_ledger_offset = p_seed_count * 2;

    WHILE v_start <= p_seed_count DO
        SET v_end = LEAST(v_start + p_batch_size - 1, p_seed_count);

        START TRANSACTION;

        INSERT INTO customer (id, name, birth_date, gender, license_issued_date)
        SELECT
            src.seq,
            CONCAT('성능고객', LPAD(src.seq, 8, '0')),
            DATE_ADD('1960-01-01', INTERVAL MOD(src.seq * 37, 18000) DAY),
            IF(MOD(src.seq, 2) = 0, 'MALE', 'FEMALE'),
            DATE_ADD('1995-01-01', INTERVAL MOD(src.seq * 29, 10000) DAY)
        FROM performance_seed_source src
        WHERE src.seq BETWEEN v_start AND v_end;

        INSERT INTO insurance_contract (
            id, customer_id, product_id, created_at, coverage_starts_at, coverage_ends_at,
            vehicle_number, coverage_limit, premium, status
        )
        SELECT
            src.seq,
            src.seq,
            src.product_id,
            DATE_SUB(src.event_at, INTERVAL (160 + MOD(src.seq, 240)) DAY),
            DATE_SUB(src.event_at, INTERVAL (30 + MOD(src.seq, 120)) DAY),
            DATE_ADD(
                DATE_SUB(src.event_at, INTERVAL (30 + MOD(src.seq, 120)) DAY),
                INTERVAL src.coverage_period_days DAY
            ),
            CONCAT(
                LPAD(10 + MOD(src.seq, 90), 2, '0'),
                ELT(MOD(src.seq, 5) + 1, '가', '나', '다', '라', '마'),
                LPAD(MOD(src.seq * 7919, 10000), 4, '0')
            ),
            src.coverage_limit,
            src.premium,
            src.contract_status
        FROM performance_seed_source src
        WHERE src.seq BETWEEN v_start AND v_end;

        INSERT INTO premium_ledger (id, contract_id, amount, payment_method, paid_at)
        SELECT
            src.seq,
            src.seq,
            src.premium,
            ELT(MOD(src.seq, 4) + 1, 'CARD', 'BANK_TRANSFER', 'VIRTUAL_ACCOUNT', 'AUTO_DEBIT'),
            DATE_SUB(src.event_at, INTERVAL (1 + MOD(src.seq, 30)) DAY)
        FROM performance_seed_source src
        WHERE src.seq BETWEEN v_start AND v_end
          AND src.contract_status = 'ACTIVE';

        INSERT INTO receipt (
            id, contract_id, manager_id, crash_time, crash_place,
            crash_detail, bill_amount, receipt_status
        )
        SELECT
            src.seq,
            src.seq,
            src.manager_id,
            src.event_at,
            ELT(MOD(src.seq, 8) + 1, '서울 강남구', '서울 송파구', '경기 성남시', '경기 수원시',
                '인천 연수구', '대전 유성구', '부산 해운대구', '광주 서구'),
            ELT(MOD(src.seq, 5) + 1, '교차로 접촉 사고', '주차 중 차량 파손', '고속도로 추돌 사고',
                '차선 변경 중 충돌', '후진 중 접촉 사고'),
            src.bill_amount,
            src.receipt_status
        FROM performance_seed_source src
        WHERE src.seq BETWEEN v_start AND v_end
          AND src.contract_status = 'ACTIVE';

        INSERT INTO claim_review (
            id, receipt_id, manager_id, decision, approved_amount, reason, reviewed_at
        )
        SELECT
            src.seq,
            src.seq,
            src.manager_id,
            IF(src.receipt_status = 'REJECTED', 'REJECTED', 'APPROVED'),
            IF(src.receipt_status = 'REJECTED', NULL, src.approved_amount),
            IF(src.receipt_status = 'REJECTED', '보장 대상 또는 제출 서류 요건을 충족하지 않음',
               '계약 보장 범위와 사고 내용 확인 완료'),
            DATE_ADD(src.event_at, INTERVAL (1 + MOD(src.seq, 3)) DAY)
        FROM performance_seed_source src
        WHERE src.seq BETWEEN v_start AND v_end
          AND src.contract_status = 'ACTIVE'
          AND src.receipt_status IN ('PAYMENT_COMPLETED', 'APPROVED', 'REJECTED');

        INSERT INTO approval_request (
            id, receipt_id, requested_by_manager_id, approval_type,
            amount, status, created_at, completed_at
        )
        SELECT
            src.seq,
            src.seq,
            src.manager_id,
            'PAYOUT',
            src.approved_amount,
            IF(src.receipt_status = 'PAYMENT_COMPLETED', 'APPROVED', 'PENDING'),
            DATE_ADD(src.event_at, INTERVAL 2 DAY),
            IF(src.receipt_status = 'PAYMENT_COMPLETED', DATE_ADD(src.event_at, INTERVAL 4 DAY), NULL)
        FROM performance_seed_source src
        WHERE src.seq BETWEEN v_start AND v_end
          AND src.contract_status = 'ACTIVE'
          AND src.receipt_status IN ('PAYMENT_COMPLETED', 'APPROVED');

        INSERT INTO approval_line (
            id, approval_request_id, manager_id, step_order, status, comment, processed_at
        )
        SELECT
            src.seq * 2 - 1,
            src.seq,
            25 + MOD(src.seq - 1, 4),
            1,
            'APPROVED',
            '지급 결재 1차 승인',
            DATE_ADD(src.event_at, INTERVAL 3 DAY)
        FROM performance_seed_source src
        WHERE src.seq BETWEEN v_start AND v_end
          AND src.contract_status = 'ACTIVE'
          AND src.receipt_status IN ('PAYMENT_COMPLETED', 'APPROVED');

        INSERT INTO approval_line (
            id, approval_request_id, manager_id, step_order, status, comment, processed_at
        )
        SELECT
            src.seq * 2,
            src.seq,
            29 + MOD(src.seq, 2),
            2,
            IF(src.receipt_status = 'PAYMENT_COMPLETED', 'APPROVED', 'PENDING'),
            IF(src.receipt_status = 'PAYMENT_COMPLETED', '지급 최종 결재 승인', NULL),
            IF(src.receipt_status = 'PAYMENT_COMPLETED', DATE_ADD(src.event_at, INTERVAL 4 DAY), NULL)
        FROM performance_seed_source src
        WHERE src.seq BETWEEN v_start AND v_end
          AND src.contract_status = 'ACTIVE'
          AND src.receipt_status IN ('PAYMENT_COMPLETED', 'APPROVED');

        INSERT INTO payout (id, receipt_id, amount, paid_at)
        SELECT
            src.seq,
            src.seq,
            src.approved_amount,
            DATE_ADD(src.event_at, INTERVAL 5 DAY)
        FROM performance_seed_source src
        WHERE src.seq BETWEEN v_start AND v_end
          AND src.contract_status = 'ACTIVE'
          AND src.receipt_status = 'PAYMENT_COMPLETED';

        INSERT INTO ledger_entry (
            id, reference_type, reference_id, account, entry_type, amount, created_at
        )
        SELECT
            src.seq * 2 - 1,
            'PREMIUM_PAYMENT',
            src.seq,
            'CASH',
            'DEBIT',
            src.premium,
            DATE_SUB(src.event_at, INTERVAL (1 + MOD(src.seq, 30)) DAY)
        FROM performance_seed_source src
        WHERE src.seq BETWEEN v_start AND v_end
          AND src.contract_status = 'ACTIVE';

        INSERT INTO ledger_entry (
            id, reference_type, reference_id, account, entry_type, amount, created_at
        )
        SELECT
            src.seq * 2,
            'PREMIUM_PAYMENT',
            src.seq,
            'PREMIUM_REVENUE',
            'CREDIT',
            src.premium,
            DATE_SUB(src.event_at, INTERVAL (1 + MOD(src.seq, 30)) DAY)
        FROM performance_seed_source src
        WHERE src.seq BETWEEN v_start AND v_end
          AND src.contract_status = 'ACTIVE';

        INSERT INTO ledger_entry (
            id, reference_type, reference_id, account, entry_type, amount, created_at
        )
        SELECT
            v_payout_ledger_offset + src.seq * 2 - 1,
            'PAYOUT',
            src.seq,
            'CLAIM_EXPENSE',
            'DEBIT',
            src.approved_amount,
            DATE_ADD(src.event_at, INTERVAL 5 DAY)
        FROM performance_seed_source src
        WHERE src.seq BETWEEN v_start AND v_end
          AND src.contract_status = 'ACTIVE'
          AND src.receipt_status = 'PAYMENT_COMPLETED';

        INSERT INTO ledger_entry (
            id, reference_type, reference_id, account, entry_type, amount, created_at
        )
        SELECT
            v_payout_ledger_offset + src.seq * 2,
            'PAYOUT',
            src.seq,
            'CASH',
            'CREDIT',
            src.approved_amount,
            DATE_ADD(src.event_at, INTERVAL 5 DAY)
        FROM performance_seed_source src
        WHERE src.seq BETWEEN v_start AND v_end
          AND src.contract_status = 'ACTIVE'
          AND src.receipt_status = 'PAYMENT_COMPLETED';

        COMMIT;
        SET v_start = v_end + 1;
    END WHILE;
END //

DELIMITER ;

CALL create_performance_seed_batches(@seed_count, @seed_batch_size);
DROP PROCEDURE create_performance_seed_batches;

ANALYZE TABLE
    customer,
    insurance_contract,
    premium_ledger,
    receipt,
    claim_review,
    payout,
    approval_request,
    approval_line,
    ledger_entry;

SELECT 'customer' AS table_name, COUNT(*) AS row_count FROM customer
UNION ALL SELECT 'insurance_contract', COUNT(*) FROM insurance_contract
UNION ALL SELECT 'premium_ledger', COUNT(*) FROM premium_ledger
UNION ALL SELECT 'receipt', COUNT(*) FROM receipt
UNION ALL SELECT 'claim_review', COUNT(*) FROM claim_review
UNION ALL SELECT 'approval_request', COUNT(*) FROM approval_request
UNION ALL SELECT 'approval_line', COUNT(*) FROM approval_line
UNION ALL SELECT 'payout', COUNT(*) FROM payout
UNION ALL SELECT 'ledger_entry', COUNT(*) FROM ledger_entry;

DROP TEMPORARY TABLE performance_seed_source;
DROP TEMPORARY TABLE performance_seed_sequence;
