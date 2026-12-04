-- SQL 실습·Slow Query 실험용 보험 업무 데이터 생성 스크립트
-- 기존 데이터를 지우지 않고 실행할 때마다 새 데이터를 추가한다.
-- 기본 10,000건이며, 실행 전 @seed_count 값을 지정하면 건수를 바꿀 수 있다.
-- 예: mysql 실행 전에 SET @seed_count = 50000; 을 실행하면 50,000건 생성

-- Docker 컨테이너의 mysql 클라이언트가 latin1로 접속해도 한글을 UTF-8로 해석하도록 한다.
SET NAMES utf8mb4;
SET @seed_count = COALESCE(@seed_count, 10000);

DROP PROCEDURE IF EXISTS seed_insurance_data;

DELIMITER //

CREATE PROCEDURE seed_insurance_data(IN p_count INT)
BEGIN
    DECLARE i INT DEFAULT 1;
    DECLARE v_customer_id BIGINT;
    DECLARE v_contract_id BIGINT;
    DECLARE v_premium_ledger_id BIGINT;
    DECLARE v_receipt_id BIGINT;
    DECLARE v_payout_id BIGINT;
    DECLARE v_approval_request_id BIGINT;
    DECLARE v_first_product_id BIGINT;
    DECLARE v_first_manager_id BIGINT;
    DECLARE v_product_id BIGINT;
    DECLARE v_adjuster_id BIGINT;
    DECLARE v_team_leader_id BIGINT;
    DECLARE v_claims_manager_id BIGINT;
    DECLARE v_coverage_limit BIGINT;
    DECLARE v_premium BIGINT;
    DECLARE v_coverage_period_days INT;
    DECLARE v_bill_amount BIGINT;
    DECLARE v_approved_amount BIGINT;
    DECLARE v_day_offset INT;
    DECLARE v_crash_time DATETIME;
    DECLARE v_coverage_starts_at DATETIME;
    DECLARE v_coverage_ends_at DATETIME;
    DECLARE v_contract_status VARCHAR(20);
    DECLARE v_receipt_status VARCHAR(20);

    IF p_count <= 0 THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = '생성 건수는 1 이상이어야 합니다.';
    END IF;

    -- 상품별 보험료·보장 한도·보장 기간 차이를 만들어 상품별 집계와 손해율을 연습한다.
    INSERT INTO insurance_product (
        name, description, coverage_limit, premium, coverage_period_days
    ) VALUES
        ('든든 운전자 자동차보험', '기본 보장을 제공하는 표준형 자동차보험', 30000000, 78000, 365),
        ('안심 운전자 자동차보험', '대인·대물 보장을 확대한 자동차보험', 50000000, 112000, 365),
        ('스마트 마일리지 자동차보험', '주행 거리에 따른 보험료 혜택을 고려한 자동차보험', 50000000, 96000, 365),
        ('프리미엄 자동차보험', '높은 보장 한도와 긴급출동 서비스를 포함한 자동차보험', 100000000, 185000, 365),
        ('가족 안심 자동차보험', '가족 운전자 보장을 고려한 자동차보험', 70000000, 143000, 365),
        ('장기 운전자 자동차보험', '2년 보장 기간을 제공하는 자동차보험', 80000000, 210000, 730);
    SET v_first_product_id = LAST_INSERT_ID();

    -- 접수·심사·결재 대기 목록에 담당자별 데이터가 나뉘도록 여러 보상 담당자를 만든다.
    INSERT INTO manager (department, title) VALUES
        ('자동차보상1팀', 'CLAIMS_ADJUSTER'),
        ('자동차보상1팀', 'CLAIMS_ADJUSTER'),
        ('자동차보상2팀', 'CLAIMS_ADJUSTER'),
        ('자동차보상1팀', 'CLAIMS_TEAM_LEADER'),
        ('자동차보상2팀', 'CLAIMS_TEAM_LEADER'),
        ('자동차보상부', 'CLAIMS_MANAGER');
    SET v_first_manager_id = LAST_INSERT_ID();

    START TRANSACTION;

    WHILE i <= p_count DO
        -- 최근 약 30개월에 걸쳐 계약·납부·사고·지급 시점을 분산한다.
        SET v_day_offset = 15 + MOD(i * 37, 900);
        SET v_crash_time = DATE_SUB(
            DATE_SUB(NOW(), INTERVAL v_day_offset DAY),
            INTERVAL MOD(i * 11, 24) HOUR
        );

        SET v_product_id = v_first_product_id + MOD(i, 6);
        SET v_adjuster_id = v_first_manager_id + MOD(i, 3);
        SET v_team_leader_id = v_first_manager_id + 3 + MOD(i, 2);
        SET v_claims_manager_id = v_first_manager_id + 5;

        -- 상품마다 계약에 복사되는 조건을 다르게 유지한다.
        CASE MOD(i, 6)
            WHEN 0 THEN
                SET v_coverage_limit = 30000000;
                SET v_premium = 78000;
                SET v_coverage_period_days = 365;
            WHEN 1 THEN
                SET v_coverage_limit = 50000000;
                SET v_premium = 112000;
                SET v_coverage_period_days = 365;
            WHEN 2 THEN
                SET v_coverage_limit = 50000000;
                SET v_premium = 96000;
                SET v_coverage_period_days = 365;
            WHEN 3 THEN
                SET v_coverage_limit = 100000000;
                SET v_premium = 185000;
                SET v_coverage_period_days = 365;
            WHEN 4 THEN
                SET v_coverage_limit = 70000000;
                SET v_premium = 143000;
                SET v_coverage_period_days = 365;
            ELSE
                SET v_coverage_limit = 80000000;
                SET v_premium = 210000;
                SET v_coverage_period_days = 730;
        END CASE;

        -- 10건 중 2건은 납부 대기 계약으로 남긴다.
        SET v_contract_status = IF(MOD(i, 10) IN (8, 9), 'PENDING_PAYMENT', 'ACTIVE');
        SET v_coverage_starts_at = DATE_SUB(v_crash_time, INTERVAL (30 + MOD(i, 120)) DAY);
        SET v_coverage_ends_at = DATE_ADD(v_coverage_starts_at, INTERVAL v_coverage_period_days DAY);

        INSERT INTO customer (name, birth_date, gender, license_issued_date)
        VALUES (
            CONCAT(
                ELT(MOD(i, 12) + 1, '김서준', '이서연', '박도윤', '최하은', '정민준', '강지우',
                    '조현우', '윤채원', '장시우', '임서윤', '한유진', '오지훈'),
                ' ', LPAD(i, 6, '0')
            ),
            DATE_SUB('2000-01-01', INTERVAL MOD(i * 83, 18000) DAY),
            IF(MOD(i, 2) = 0, 'MALE', 'FEMALE'),
            DATE_SUB('2020-01-01', INTERVAL MOD(i * 29, 5000) DAY)
        );
        SET v_customer_id = LAST_INSERT_ID();

        INSERT INTO insurance_contract (
            customer_id, product_id, created_at,
            coverage_starts_at, coverage_ends_at,
            vehicle_number, coverage_limit, premium, status
        ) VALUES (
            v_customer_id, v_product_id,
            DATE_SUB(v_coverage_starts_at, INTERVAL (10 + MOD(i, 80)) DAY),
            v_coverage_starts_at, v_coverage_ends_at,
            CONCAT(LPAD(10 + MOD(i, 90), 2, '0'), ELT(MOD(i, 5) + 1, '가', '나', '다', '라', '마'),
                   LPAD(MOD(i * 7919, 10000), 4, '0')),
            v_coverage_limit, v_premium, v_contract_status
        );
        SET v_contract_id = LAST_INSERT_ID();

        -- 활성 계약만 납부와 보험료 원장을 만든다.
        IF v_contract_status = 'ACTIVE' THEN
            INSERT INTO premium_ledger (contract_id, amount, payment_method, paid_at)
            VALUES (
                v_contract_id, v_premium,
                ELT(MOD(i, 4) + 1, 'CARD', 'BANK_TRANSFER', 'VIRTUAL_ACCOUNT', 'AUTO_DEBIT'),
                DATE_ADD(v_coverage_starts_at, INTERVAL MOD(i, 5) DAY)
            );
            SET v_premium_ledger_id = LAST_INSERT_ID();

            INSERT INTO ledger_entry (reference_type, reference_id, account, entry_type, amount, created_at)
            VALUES
                ('PREMIUM_PAYMENT', v_premium_ledger_id, 'CASH', 'DEBIT', v_premium,
                    DATE_ADD(v_coverage_starts_at, INTERVAL MOD(i, 5) DAY)),
                ('PREMIUM_PAYMENT', v_premium_ledger_id, 'PREMIUM_REVENUE', 'CREDIT', v_premium,
                    DATE_ADD(v_coverage_starts_at, INTERVAL MOD(i, 5) DAY));
        END IF;

        -- 납부 대기 계약과 일부 활성 계약은 사고 접수가 없어 계약 조회·LEFT JOIN 문제에 사용한다.
        IF v_contract_status = 'ACTIVE' AND MOD(i, 10) < 8 THEN
            SET v_bill_amount = 300000 + MOD(i * 130000, 14700000);
            SET v_approved_amount = GREATEST(100000, v_bill_amount - (MOD(i, 4) * 100000));

            CASE MOD(i, 8)
                WHEN 0 THEN SET v_receipt_status = 'PAYMENT_COMPLETED';
                WHEN 1 THEN SET v_receipt_status = 'PAYMENT_COMPLETED';
                WHEN 2 THEN SET v_receipt_status = 'APPROVED';
                WHEN 3 THEN SET v_receipt_status = 'APPROVED';
                WHEN 4 THEN SET v_receipt_status = 'REVIEW_START';
                WHEN 5 THEN SET v_receipt_status = 'REJECTED';
                ELSE SET v_receipt_status = 'RECEIVED';
            END CASE;

            INSERT INTO receipt (
                contract_id, manager_id, crash_time, crash_place,
                crash_detail, bill_amount, receipt_status
            ) VALUES (
                v_contract_id, v_adjuster_id, v_crash_time,
                ELT(MOD(i, 8) + 1, '서울 강남구', '서울 송파구', '경기 성남시', '경기 수원시',
                    '인천 연수구', '대전 유성구', '부산 해운대구', '광주 서구'),
                ELT(MOD(i, 5) + 1, '교차로 접촉 사고', '주차 중 차량 파손', '고속도로 추돌 사고',
                    '차선 변경 중 충돌', '후진 중 접촉 사고'),
                v_bill_amount, v_receipt_status
            );
            SET v_receipt_id = LAST_INSERT_ID();

            IF v_receipt_status IN ('PAYMENT_COMPLETED', 'APPROVED') THEN
                INSERT INTO claim_review (receipt_id, manager_id, decision, approved_amount, reason, reviewed_at)
                VALUES (
                    v_receipt_id, v_adjuster_id, 'APPROVED', v_approved_amount,
                    '계약 보장 범위와 사고 내용 확인 완료',
                    DATE_ADD(v_crash_time, INTERVAL 1 + MOD(i, 3) DAY)
                );
            ELSEIF v_receipt_status = 'REJECTED' THEN
                INSERT INTO claim_review (receipt_id, manager_id, decision, approved_amount, reason, reviewed_at)
                VALUES (
                    v_receipt_id, v_adjuster_id, 'REJECTED', NULL,
                    '보장 대상 또는 제출 서류 요건을 충족하지 않음',
                    DATE_ADD(v_crash_time, INTERVAL 1 + MOD(i, 3) DAY)
                );
            END IF;

            -- 승인 접수는 결재 대기, 지급 완료 접수는 결재 완료 상태로 만든다.
            IF v_receipt_status IN ('PAYMENT_COMPLETED', 'APPROVED') THEN
                INSERT INTO approval_request (
                    receipt_id, requested_by_manager_id, approval_type,
                    amount, status, created_at, completed_at
                ) VALUES (
                    v_receipt_id, v_adjuster_id, 'PAYOUT', v_approved_amount,
                    IF(v_receipt_status = 'PAYMENT_COMPLETED', 'APPROVED', 'PENDING'),
                    DATE_ADD(v_crash_time, INTERVAL 2 DAY),
                    IF(v_receipt_status = 'PAYMENT_COMPLETED', DATE_ADD(v_crash_time, INTERVAL 4 DAY), NULL)
                );
                SET v_approval_request_id = LAST_INSERT_ID();

                IF v_receipt_status = 'PAYMENT_COMPLETED' THEN
                    INSERT INTO approval_line (
                        approval_request_id, manager_id, step_order, status, comment, processed_at
                    ) VALUES
                        (v_approval_request_id, v_team_leader_id, 1, 'APPROVED', '지급 결재 승인', DATE_ADD(v_crash_time, INTERVAL 3 DAY)),
                        (v_approval_request_id, v_claims_manager_id, 2, 'APPROVED', '지급 최종 결재 승인', DATE_ADD(v_crash_time, INTERVAL 4 DAY));

                    INSERT INTO payout (receipt_id, amount, paid_at)
                    VALUES (v_receipt_id, v_approved_amount, DATE_ADD(v_crash_time, INTERVAL 5 + MOD(i, 4) DAY));
                    SET v_payout_id = LAST_INSERT_ID();

                    INSERT INTO ledger_entry (reference_type, reference_id, account, entry_type, amount, created_at)
                    VALUES
                        ('PAYOUT', v_payout_id, 'CLAIM_EXPENSE', 'DEBIT', v_approved_amount,
                            DATE_ADD(v_crash_time, INTERVAL 5 + MOD(i, 4) DAY)),
                        ('PAYOUT', v_payout_id, 'CASH', 'CREDIT', v_approved_amount,
                            DATE_ADD(v_crash_time, INTERVAL 5 + MOD(i, 4) DAY));
                ELSE
                    INSERT INTO approval_line (approval_request_id, manager_id, step_order, status, comment, processed_at)
                    VALUES
                        (v_approval_request_id, v_team_leader_id, 1, 'APPROVED', '지급 결재 승인', DATE_ADD(v_crash_time, INTERVAL 3 DAY)),
                        (v_approval_request_id, v_claims_manager_id, 2, 'PENDING', NULL, NULL);
                END IF;
            END IF;
        END IF;

        -- 대량 삽입 때 undo log와 하나의 트랜잭션 크기가 과도해지지 않도록 나눈다.
        IF MOD(i, 1000) = 0 THEN
            COMMIT;
            START TRANSACTION;
        END IF;

        SET i = i + 1;
    END WHILE;

    COMMIT;
END //

DELIMITER ;

CALL seed_insurance_data(@seed_count);
DROP PROCEDURE seed_insurance_data;
