ALTER TABLE manager
    ADD COLUMN clearance_level VARCHAR(16) NOT NULL DEFAULT 'GRADE_3',
    ADD CONSTRAINT chk_manager_clearance_level
        CHECK (clearance_level IN ('GRADE_1', 'GRADE_2', 'GRADE_3'));
