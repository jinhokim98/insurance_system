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

-- 10. SQL 집계·결재·윈도 함수 연습용 추가 데이터
INSERT INTO customer
    (id, name, birth_date, gender, license_issued_date)
VALUES
    (7, '송지아', '1991-04-17', 'FEMALE', '2011-08-09'),
    (8, '오준혁', '1983-09-02', 'MALE', '2003-05-14');

INSERT INTO insurance_product
    (id, name, description, coverage_limit, premium, coverage_period_days)
VALUES
    (5, '안심 운전자 보장', '자기차량 손해와 긴급 출동을 포함한 자동차 보장', 30000000, 150000, 365);

INSERT INTO manager
    (id, department, title)
VALUES
    (5, '자동차 심사팀', 'CLAIMS_MANAGER'),
    (6, '인사발령 대기', 'UNASSIGNED');

INSERT INTO insurance_contract
    (id, customer_id, product_id, created_at, coverage_starts_at,
     coverage_ends_at, vehicle_number, coverage_limit, premium, status)
VALUES
    (9, 1, 1, '2026-09-03 10:20:00', '2026-09-10 00:00:00', '2027-09-10 00:00:00', '44자3333', 20000000, 100000, 'ACTIVE'),
    (10, 7, 2, '2026-09-15 14:00:00', '2026-09-20 00:00:00', '2027-09-20 00:00:00', '55차4444', 50000000, 240000, 'ACTIVE'),
    (11, 8, 5, '2026-10-12 09:10:00', '2026-10-15 00:00:00', '2027-10-15 00:00:00', '66카5555', 30000000, 150000, 'ACTIVE'),
    (12, 7, 4, '2026-10-25 11:30:00', '2026-11-01 00:00:00', '2028-11-01 00:00:00', '77타6666', 100000000, 450000, 'ACTIVE'),
    (13, 6, 3, '2026-11-18 15:00:00', '2026-11-25 00:00:00', '2027-02-23 00:00:00', '88파7777', 10000000, 50000, 'PENDING_PAYMENT');

INSERT INTO premium_ledger
    (id, contract_id, amount, payment_method, paid_at)
VALUES
    (8, 9, 100000, 'CARD', '2026-09-03 10:25:00'),
    (9, 10, 240000, 'TRANSFER', '2026-09-15 14:05:00'),
    (10, 11, 150000, 'CARD', '2026-10-12 09:15:00'),
    (11, 12, 450000, 'TRANSFER', '2026-10-25 11:35:00');

INSERT INTO receipt
    (id, contract_id, manager_id, crash_time, crash_place,
     crash_detail, bill_amount, receipt_status)
VALUES
    (8, 9, 1, '2026-09-18 09:30:00', '서울시 영등포구 여의대로', '주차 중 상대 차량의 문이 접촉하여 도장이 손상됨', 900000, 'PAYMENT_COMPLETED'),
    (9, 10, 2, '2026-10-05 17:20:00', '경기도 수원시 영통구', '고속도로 진입 중 앞 차량 급정거로 추돌함', 3800000, 'APPROVED'),
    (10, 11, 5, '2026-11-12 13:10:00', '서울시 서초구 반포대로', '주차장 기둥과 접촉하여 차량 측면이 파손됨', 1300000, 'REVIEW_START'),
    (11, 12, 1, '2026-11-13 20:40:00', '경기도 고양시 일산동구', '사고 경위가 불명확한 접수', 5000000, 'REJECTED'),
    (12, 2, 1, '2026-11-14 08:50:00', '서울시 강서구 공항대로', '신호 대기 중 뒤 차량이 추돌함', 2400000, 'PAYMENT_COMPLETED'),
    (13, 5, 4, '2026-11-16 15:30:00', '서울시 용산구 한강대로', '다중 추돌 사고로 차량 전면과 측면이 파손됨', 50000000, 'APPROVED'),
    (14, 3, NULL, '2026-11-19 18:00:00', '서울시 동작구 사당로', '좁은 골목길에서 주차 차량과 접촉함', 700000, 'RECEIVED');

INSERT INTO claim_review
    (id, receipt_id, manager_id, decision, approved_amount, reason, reviewed_at)
VALUES
    (4, 8, 1, 'APPROVED', 900000, '사진과 수리 견적서를 확인하여 전액 승인함', '2026-09-20 11:10:00'),
    (5, 9, 2, 'APPROVED', 3600000, '면책 금액을 제외하고 일부 승인함', '2026-10-08 16:20:00'),
    (6, 11, 1, 'REJECTED', NULL, '보장 개시 전 사고 가능성이 있어 지급을 거절함', '2026-11-14 10:30:00'),
    (7, 12, 1, 'APPROVED', 2400000, '수리 견적서와 블랙박스 자료를 확인하여 승인함', '2026-11-15 09:40:00'),
    (8, 13, 4, 'APPROVED', 45000000, '고액 사고로 결재 절차를 거쳐 지급 대기 상태임', '2026-11-17 14:10:00');

INSERT INTO payout
    (id, receipt_id, amount, paid_at)
VALUES
    (2, 8, 900000, '2026-09-21 09:30:00'),
    (3, 12, 2400000, '2026-11-15 10:00:00');

INSERT INTO approval_request
    (id, receipt_id, requested_by_manager_id, approval_type, amount, status, created_at, completed_at)
VALUES
    (1, 5, 4, 'PAYOUT', 10000000, 'APPROVED', '2026-08-07 12:00:00', '2026-08-08 08:40:00'),
    (2, 12, 1, 'PAYOUT', 2400000, 'APPROVED', '2026-11-15 09:45:00', '2026-11-15 09:58:00'),
    (3, 13, 4, 'PAYOUT', 45000000, 'PENDING', '2026-11-17 14:20:00', NULL);

INSERT INTO approval_line
    (id, approval_request_id, manager_id, step_order, status, comment, processed_at)
VALUES
    (1, 1, 2, 1, 'APPROVED', '심사 승인 금액 확인', '2026-08-07 15:00:00'),
    (2, 1, 4, 2, 'APPROVED', '고액 지급 승인', '2026-08-08 08:40:00'),
    (3, 2, 2, 1, 'APPROVED', '지급 금액 확인', '2026-11-15 09:50:00'),
    (4, 2, 5, 2, 'APPROVED', '최종 지급 승인', '2026-11-15 09:58:00'),
    (5, 3, 2, 1, 'PENDING', NULL, NULL),
    (6, 3, 5, 2, 'PENDING', NULL, NULL);

INSERT INTO ledger_entry
    (id, reference_type, reference_id, account, entry_type, amount, created_at)
VALUES
    (17, 'PREMIUM_PAYMENT', 8, 'CASH', 'DEBIT', 100000, '2026-09-03 10:25:00'),
    (18, 'PREMIUM_PAYMENT', 8, 'PREMIUM_REVENUE', 'CREDIT', 100000, '2026-09-03 10:25:00'),
    (19, 'PREMIUM_PAYMENT', 9, 'CASH', 'DEBIT', 240000, '2026-09-15 14:05:00'),
    (20, 'PREMIUM_PAYMENT', 9, 'PREMIUM_REVENUE', 'CREDIT', 240000, '2026-09-15 14:05:00'),
    (21, 'PREMIUM_PAYMENT', 10, 'CASH', 'DEBIT', 150000, '2026-10-12 09:15:00'),
    (22, 'PREMIUM_PAYMENT', 10, 'PREMIUM_REVENUE', 'CREDIT', 150000, '2026-10-12 09:15:00'),
    (23, 'PREMIUM_PAYMENT', 11, 'CASH', 'DEBIT', 450000, '2026-10-25 11:35:00'),
    (24, 'PREMIUM_PAYMENT', 11, 'PREMIUM_REVENUE', 'CREDIT', 450000, '2026-10-25 11:35:00'),
    (25, 'PAYOUT', 2, 'CLAIM_EXPENSE', 'DEBIT', 900000, '2026-09-21 09:30:00'),
    (26, 'PAYOUT', 2, 'CASH', 'CREDIT', 900000, '2026-09-21 09:30:00'),
    (27, 'PAYOUT', 3, 'CLAIM_EXPENSE', 'DEBIT', 2400000, '2026-11-15 10:00:00'),
    (28, 'PAYOUT', 3, 'CASH', 'CREDIT', 2400000, '2026-11-15 10:00:00');

-- 확인용 조회
SELECT receipt_status, COUNT(*) AS receipt_count
FROM receipt
GROUP BY receipt_status
ORDER BY receipt_status;

SELECT reference_type, COUNT(*) AS ledger_count, SUM(amount) AS total_amount
FROM ledger_entry
GROUP BY reference_type
ORDER BY reference_type;
