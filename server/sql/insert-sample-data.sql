-- 샘플 데이터 입력용 SQL
-- 실행 전 주의:
-- 1. 아래 초기화 구문은 보험 시스템 개발 데이터를 모두 삭제한다.
-- 2. 운영 DB에서는 절대 실행하지 않는다.
-- 3. 외래키 순서에 맞춰 위에서부터 순서대로 샘플 데이터를 입력한다.

USE insurance_system;

-- 0. 보험 시스템 개발 데이터 초기화
SET FOREIGN_KEY_CHECKS = 0;

TRUNCATE TABLE approval_line;
TRUNCATE TABLE approval_request;
TRUNCATE TABLE daily_closing;
TRUNCATE TABLE ledger_entry;
TRUNCATE TABLE payout;
TRUNCATE TABLE claim_review;
TRUNCATE TABLE receipt;
TRUNCATE TABLE premium_ledger;
TRUNCATE TABLE insurance_contract;
TRUNCATE TABLE manager;
TRUNCATE TABLE insurance_product;
TRUNCATE TABLE customer;

SET FOREIGN_KEY_CHECKS = 1;

-- 1. 고객
INSERT INTO customer
    (id, name, birth_date, gender, license_issued_date)
VALUES
    (1, '김민수', '1992-03-15', 'MALE', '2012-07-20'),
    (2, '이서연', '1995-08-22', 'FEMALE', '2015-03-11'),
    (3, '박지훈', '1988-11-03', 'MALE', '2008-06-17'),
    (4, '최하은', '1999-01-28', 'FEMALE', '2018-09-04'),
    (5, '정도현', '1985-06-10', 'MALE', '2004-12-01'),
    (6, '한유진', '2000-12-19', 'FEMALE', '2020-02-25');

-- 2. 보험상품
INSERT INTO insurance_product
    (id, name, description, coverage_limit, premium, coverage_period_days)
VALUES
    (1, '기본 자동차 대물배상', '일상적인 자동차 사고의 대물 손해를 보장하는 상품', 20000000, 100000, 365),
    (2, '든든 자동차 종합보장', '대물 및 차량 수리 비용을 폭넓게 보장하는 상품', 50000000, 240000, 365),
    (3, '단기 운전자 보장', '단기간 차량을 운행하는 고객을 위한 상품', 10000000, 50000, 90),
    (4, '프리미엄 자동차 보장', '고액 사고에 대비한 프리미엄 보장 상품', 100000000, 450000, 730);

-- 3. 보험사 담당자
INSERT INTO manager
    (id, department, title)
VALUES
    (1, '자동차 보상팀', 'CLAIMS_ADJUSTER'),
    (2, '자동차 심사팀', 'CLAIMS_TEAM_LEADER'),
    (3, '고객지원팀', 'COMPLIANCE_AUDITOR'),
    (4, '고액사고 전담팀', 'PAYOUT_AUTHORIZER');

-- 4. 계약
-- 현재 날짜 기준으로 보장 기간이 유효한 계약과 납부 대기 계약을 함께 만든다.
INSERT INTO insurance_contract
    (id, customer_id, product_id, created_at, coverage_starts_at,
     coverage_ends_at, vehicle_number, coverage_limit, premium, status)
VALUES
    (1, 1, 1, '2026-01-01 09:00:00', '2026-01-05 00:00:00', '2027-01-05 00:00:00', '12가3456', 20000000, 100000, 'ACTIVE'),
    (2, 1, 2, '2026-02-10 10:00:00', '2026-02-15 00:00:00', '2027-02-15 00:00:00', '34나5678', 50000000, 240000, 'ACTIVE'),
    (3, 2, 1, '2026-03-01 11:00:00', '2026-03-05 00:00:00', '2027-03-05 00:00:00', '56다7890', 20000000, 100000, 'ACTIVE'),
    (4, 3, 3, '2026-04-12 13:00:00', '2026-04-15 00:00:00', '2026-07-14 00:00:00', '78라1234', 10000000, 50000, 'ACTIVE'),
    (5, 4, 4, '2026-05-20 14:00:00', '2026-05-25 00:00:00', '2028-05-25 00:00:00', '89마2345', 100000000, 450000, 'ACTIVE'),
    (6, 5, 2, '2026-06-01 15:00:00', '2026-06-05 00:00:00', '2027-06-05 00:00:00', '11바6789', 50000000, 240000, 'ACTIVE'),
    (7, 6, 1, '2026-11-10 16:00:00', '2026-11-20 00:00:00', '2027-11-20 00:00:00', '22사1111', 20000000, 100000, 'PENDING_PAYMENT'),
    (8, 2, 3, '2026-10-01 09:30:00', '2026-10-05 00:00:00', '2027-01-03 00:00:00', '33아2222', 10000000, 50000, 'ACTIVE');

-- 5. 보험료 납부 내역
-- ACTIVE 계약에는 보험료 납부 내역을 연결한다.
INSERT INTO premium_ledger
    (id, contract_id, amount, payment_method, paid_at)
VALUES
    (1, 1, 100000, 'CARD', '2026-01-01 09:05:00'),
    (2, 2, 240000, 'TRANSFER', '2026-02-10 10:05:00'),
    (3, 3, 100000, 'CARD', '2026-03-01 11:05:00'),
    (4, 4, 50000, 'CARD', '2026-04-12 13:05:00'),
    (5, 5, 450000, 'TRANSFER', '2026-05-20 14:05:00'),
    (6, 6, 240000, 'CARD', '2026-06-01 15:05:00'),
    (7, 8, 50000, 'TRANSFER', '2026-10-01 09:35:00');

-- 6. 사고 접수
-- 상태별 화면을 확인할 수 있도록 다양한 진행 상태를 만든다.
INSERT INTO receipt
    (id, contract_id, manager_id, crash_time, crash_place,
     crash_detail, bill_amount, receipt_status)
VALUES
    (1, 1, NULL, '2026-11-10 08:30:00', '서울시 강남구 테헤란로',
     '주차장에서 후진 중 다른 차량과 접촉함', 800000, 'RECEIVED'),
    (2, 2, 1, '2026-10-25 18:20:00', '경기도 성남시 분당구',
     '교차로에서 차선 변경 중 측면 충돌 발생', 3200000, 'REVIEW_START'),
    (3, 3, 2, '2026-09-12 12:10:00', '서울시 마포구 월드컵북로',
     '신호 대기 중 후방 차량이 추돌함', 1500000, 'APPROVED'),
    (4, 4, 1, '2026-06-20 21:40:00', '부산시 해운대구 해운대해변로',
     '보장 기간 중 경미한 접촉 사고가 발생함', 600000, 'REJECTED'),
    (5, 5, 4, '2026-08-03 16:00:00', '서울시 송파구 올림픽로',
     '주행 중 앞 차량과 추돌하여 차량 전면이 파손됨', 12000000, 'PAYMENT_COMPLETED'),
    (6, 6, 3, '2026-11-05 10:15:00', '인천시 남동구 예술로',
     '주차된 차량의 범퍼를 손상함', 450000, 'RECEIVED'),
    (7, 8, 2, '2026-10-20 14:50:00', '대전시 서구 둔산대로',
     '교차로 진입 중 상대 차량과 충돌함', 2800000, 'REVIEW_START');

-- 7. 심사 결과
INSERT INTO claim_review
    (id, receipt_id, manager_id, decision, approved_amount, reason, reviewed_at)
VALUES
    (1, 3, 2, 'APPROVED', 1200000, '사고 내용과 청구 자료를 확인하여 일부 금액을 승인함', '2026-09-15 10:00:00'),
    (2, 4, 1, 'REJECTED', NULL, '제출된 사고 자료만으로는 보장 대상 사고임을 확인하기 어려움', '2026-06-25 14:30:00'),
    (3, 5, 4, 'APPROVED', 10000000, '수리 견적서와 사고 내용을 확인하여 승인함', '2026-08-07 11:20:00');

-- 8. 보험금 지급
INSERT INTO payout
    (id, receipt_id, amount, paid_at)
VALUES
    (1, 5, 10000000, '2026-08-08 09:00:00');

-- 9. 사내 원장
-- 보험료 납부와 보험금 지급을 각각 원장에 기록한다.
INSERT INTO ledger_entry
    (id, reference_type, reference_id, account,
     entry_type, amount, created_at)
VALUES
    (1, 'PREMIUM_PAYMENT', 1, 'CASH', 'DEBIT', 100000, '2026-01-01 09:05:00'),
    (2, 'PREMIUM_PAYMENT', 1, 'PREMIUM_REVENUE', 'CREDIT', 100000, '2026-01-01 09:05:00'),
    (3, 'PREMIUM_PAYMENT', 2, 'CASH', 'DEBIT', 240000, '2026-02-10 10:05:00'),
    (4, 'PREMIUM_PAYMENT', 2, 'PREMIUM_REVENUE', 'CREDIT', 240000, '2026-02-10 10:05:00'),
    (5, 'PREMIUM_PAYMENT', 3, 'CASH', 'DEBIT', 100000, '2026-03-01 11:05:00'),
    (6, 'PREMIUM_PAYMENT', 3, 'PREMIUM_REVENUE', 'CREDIT', 100000, '2026-03-01 11:05:00'),
    (7, 'PREMIUM_PAYMENT', 4, 'CASH', 'DEBIT', 50000, '2026-04-12 13:05:00'),
    (8, 'PREMIUM_PAYMENT', 4, 'PREMIUM_REVENUE', 'CREDIT', 50000, '2026-04-12 13:05:00'),
    (9, 'PREMIUM_PAYMENT', 5, 'CASH', 'DEBIT', 450000, '2026-05-20 14:05:00'),
    (10, 'PREMIUM_PAYMENT', 5, 'PREMIUM_REVENUE', 'CREDIT', 450000, '2026-05-20 14:05:00'),
    (11, 'PREMIUM_PAYMENT', 6, 'CASH', 'DEBIT', 240000, '2026-06-01 15:05:00'),
    (12, 'PREMIUM_PAYMENT', 6, 'PREMIUM_REVENUE', 'CREDIT', 240000, '2026-06-01 15:05:00'),
    (13, 'PREMIUM_PAYMENT', 7, 'CASH', 'DEBIT', 50000, '2026-10-01 09:35:00'),
    (14, 'PREMIUM_PAYMENT', 7, 'PREMIUM_REVENUE', 'CREDIT', 50000, '2026-10-01 09:35:00'),
    (15, 'PAYOUT', 1, 'CLAIM_EXPENSE', 'DEBIT', 10000000, '2026-08-08 09:00:00'),
    (16, 'PAYOUT', 1, 'CASH', 'CREDIT', 10000000, '2026-08-08 09:00:00');

-- 확인용 조회
SELECT receipt_status, COUNT(*) AS receipt_count
FROM receipt
GROUP BY receipt_status
ORDER BY receipt_status;

SELECT reference_type, COUNT(*) AS ledger_count, SUM(amount) AS total_amount
FROM ledger_entry
GROUP BY reference_type
ORDER BY reference_type;
