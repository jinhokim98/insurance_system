USE insurance_system;

CREATE TABLE manager (
   id BIGINT NOT NULL AUTO_INCREMENT,
   department TEXT NOT NULL,
   title VARCHAR(30) NOT NULL,
   PRIMARY KEY (id),
   CONSTRAINT chk_manager_title
       CHECK (title IN (
           'UNASSIGNED',
           'CLAIMS_ADJUSTER',
           'CLAIMS_TEAM_LEADER',
           'CLAIMS_MANAGER',
           'PAYOUT_AUTHORIZER',
           'COMPLIANCE_AUDITOR'
       ))
);
