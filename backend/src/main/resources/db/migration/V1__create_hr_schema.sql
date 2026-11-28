CREATE TABLE departments (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    code VARCHAR(30) NOT NULL,
    name VARCHAR(150) NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uk_department_code UNIQUE (code)
) ENGINE=InnoDB;

CREATE TABLE employees (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    employee_code VARCHAR(30) NOT NULL,
    full_name VARCHAR(150) NOT NULL,
    email VARCHAR(254) NOT NULL,
    department_id BIGINT NOT NULL,
    manager_id BIGINT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uk_employee_code UNIQUE (employee_code),
    CONSTRAINT uk_employee_email UNIQUE (email),
    CONSTRAINT fk_employee_department FOREIGN KEY (department_id) REFERENCES departments(id),
    CONSTRAINT fk_employee_manager FOREIGN KEY (manager_id) REFERENCES employees(id),
    INDEX idx_employee_department (department_id),
    INDEX idx_employee_manager (manager_id)
) ENGINE=InnoDB;

CREATE TABLE users (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    employee_id BIGINT NULL,
    username VARCHAR(60) NOT NULL,
    password_hash VARCHAR(100) NOT NULL,
    role VARCHAR(20) NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uk_user_username UNIQUE (username),
    CONSTRAINT uk_user_employee UNIQUE (employee_id),
    CONSTRAINT fk_user_employee FOREIGN KEY (employee_id) REFERENCES employees(id),
    CONSTRAINT ck_user_role CHECK (role IN ('ADMIN', 'MANAGER', 'EMPLOYEE')),
    CONSTRAINT ck_user_employee CHECK (role = 'ADMIN' OR employee_id IS NOT NULL)
) ENGINE=InnoDB;

CREATE TABLE leave_requests (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    employee_id BIGINT NOT NULL,
    from_date DATE NOT NULL,
    to_date DATE NOT NULL,
    reason VARCHAR(1000) NOT NULL,
    status VARCHAR(20) NOT NULL,
    approver_id BIGINT NULL,
    approved_at DATETIME(6) NULL,
    rejection_reason VARCHAR(1000) NULL,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT fk_leave_employee FOREIGN KEY (employee_id) REFERENCES employees(id),
    CONSTRAINT fk_leave_approver FOREIGN KEY (approver_id) REFERENCES employees(id),
    CONSTRAINT ck_leave_dates CHECK (from_date <= to_date),
    CONSTRAINT ck_leave_status CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED')),
    CONSTRAINT ck_leave_decision CHECK (
        (status = 'PENDING' AND approver_id IS NULL AND approved_at IS NULL AND rejection_reason IS NULL)
        OR (status = 'APPROVED' AND approver_id IS NOT NULL AND approved_at IS NOT NULL AND rejection_reason IS NULL)
        OR (status = 'REJECTED' AND approver_id IS NOT NULL AND approved_at IS NOT NULL AND rejection_reason IS NOT NULL AND LENGTH(TRIM(rejection_reason)) > 0)
    ),
    INDEX idx_leave_employee_dates (employee_id, status, from_date, to_date),
    INDEX idx_leave_status (status)
) ENGINE=InnoDB;
