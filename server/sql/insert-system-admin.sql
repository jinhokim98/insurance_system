INSERT INTO manager (department, title, clearance_level)
SELECT '시스템관리팀', 'SYSTEM_ADMIN', 'GRADE_3'
WHERE NOT EXISTS (SELECT 1 FROM manager WHERE title = 'SYSTEM_ADMIN');

SELECT id, department, title, clearance_level
FROM manager
WHERE title = 'SYSTEM_ADMIN'
ORDER BY id;
