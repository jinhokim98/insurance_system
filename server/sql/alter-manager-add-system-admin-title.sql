ALTER TABLE manager
    DROP CHECK chk_manager_title,
    ADD CONSTRAINT chk_manager_title_with_system_admin CHECK (title IN (
        'UNASSIGNED', 'CLAIMS_ADJUSTER', 'CLAIMS_TEAM_LEADER', 'CLAIMS_MANAGER',
        'PAYOUT_AUTHORIZER', 'COMPLIANCE_AUDITOR', 'SYSTEM_ADMIN'
    ));
