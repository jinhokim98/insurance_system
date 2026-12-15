USE insurance_system;

CREATE TABLE manager (
   id BIGINT NOT NULL AUTO_INCREMENT,
   department TEXT NOT NULL,
   title VARCHAR(30) NOT NULL,
   clearance_level VARCHAR(16) NOT NULL DEFAULT 'GRADE_3',
   CONSTRAINT chk_manager_clearance_level CHECK (clearance_level IN ('GRADE_1', 'GRADE_2', 'GRADE_3')),
   PRIMARY KEY (id),
   CONSTRAINT chk_manager_title
       CHECK (title IN (
           'UNASSIGNED',
           'CLAIMS_ADJUSTER',
           'CLAIMS_TEAM_LEADER',
           'CLAIMS_MANAGER',
           'PAYOUT_AUTHORIZER',
           'COMPLIANCE_AUDITOR', 'SYSTEM_ADMIN'
       ))
);
