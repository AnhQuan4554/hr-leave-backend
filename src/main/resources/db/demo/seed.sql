INSERT INTO departments(code, name, active, created_at, updated_at) VALUES
('IT', 'Công nghệ thông tin', TRUE, NOW(6), NOW(6)),
('HR', 'Nhân sự', TRUE, NOW(6), NOW(6));

INSERT INTO employees(employee_code, full_name, email, department_id, active, created_at, updated_at) VALUES
('M001', 'Nguyễn Minh Anh', 'manager@example.test', (SELECT id FROM departments WHERE code='IT'), TRUE, NOW(6), NOW(6)),
('M002', 'Trần Hoài Nam', 'manager2@example.test', (SELECT id FROM departments WHERE code='HR'), TRUE, NOW(6), NOW(6));

INSERT INTO employees(employee_code, full_name, email, department_id, manager_id, active, created_at, updated_at) VALUES
('E001', 'Lê Thu Hà', 'employee@example.test', (SELECT id FROM departments WHERE code='IT'),
    (SELECT id FROM employees WHERE employee_code='M001'), TRUE, NOW(6), NOW(6)),
('E002', 'Phạm Đức Huy', 'employee2@example.test', (SELECT id FROM departments WHERE code='HR'),
    (SELECT id FROM employees WHERE employee_code='M002'), TRUE, NOW(6), NOW(6));
