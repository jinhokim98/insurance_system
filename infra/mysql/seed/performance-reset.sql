-- 주의: insurance_system의 업무 데이터를 모두 삭제한다.
-- 성능 실험 전용 초기화 스크립트이며 운영 데이터에는 절대 실행하지 않는다.

USE insurance_system;

SET FOREIGN_KEY_CHECKS = 0;

TRUNCATE TABLE approval_line;
TRUNCATE TABLE approval_request;
TRUNCATE TABLE claim_review;
TRUNCATE TABLE payout;
TRUNCATE TABLE ledger_entry;
TRUNCATE TABLE receipt;
TRUNCATE TABLE premium_ledger;
TRUNCATE TABLE daily_closing;
TRUNCATE TABLE insurance_contract;
TRUNCATE TABLE manager;
TRUNCATE TABLE insurance_product;
TRUNCATE TABLE customer;

SET FOREIGN_KEY_CHECKS = 1;
