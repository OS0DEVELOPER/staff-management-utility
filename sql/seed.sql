-- Sample seed data for local MySQL testing
USE staff_management;

INSERT IGNORE INTO departments (code, name) VALUES
    ('ENG', 'Engineering'),
    ('QA', 'Quality Engineering'),
    ('OPS', 'IT Operations'),
    ('HR', 'Human Resources');

INSERT IGNORE INTO staff (employee_code, full_name, email, role, department_id, salary, status, hire_date) VALUES
    ('EMP-1001', 'Aarav Kulkarni', 'aarav.kulkarni@company.com', 'Backend Engineer', 1, 850000.00, 'ACTIVE', '2024-06-15'),
    ('EMP-1002', 'Meera Deshmukh', 'meera.deshmukh@company.com', 'QA Automation Lead', 2, 920000.00, 'ACTIVE', '2023-11-01'),
    ('EMP-1003', 'Rohan Joshi', 'rohan.joshi@company.com', 'DevOps Engineer', 3, 780000.00, 'ON_LEAVE', '2025-01-20');
