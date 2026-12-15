-- Module 4: HR & Payroll
-- Standard SQL compatible with both MySQL 8 and H2 (MODE=MySQL).

CREATE TABLE departments (
    id BIGINT NOT NULL AUTO_INCREMENT,
    code VARCHAR(50) NOT NULL,
    name VARCHAR(150) NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_departments PRIMARY KEY (id),
    CONSTRAINT uk_departments_code UNIQUE (code)
);

CREATE TABLE employees (
    id BIGINT NOT NULL AUTO_INCREMENT,
    employee_code VARCHAR(50) NOT NULL,
    full_name VARCHAR(150) NOT NULL,
    email VARCHAR(150) NOT NULL,
    department_id BIGINT NOT NULL,
    designation VARCHAR(100) NOT NULL,
    joining_date DATE NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_employees PRIMARY KEY (id),
    CONSTRAINT uk_employees_code UNIQUE (employee_code),
    CONSTRAINT uk_employees_email UNIQUE (email),
    CONSTRAINT fk_employees_department FOREIGN KEY (department_id) REFERENCES departments (id)
);

CREATE TABLE salary_structures (
    id BIGINT NOT NULL AUTO_INCREMENT,
    employee_id BIGINT NOT NULL,
    basic_salary DECIMAL(15, 2) NOT NULL,
    allowances DECIMAL(15, 2) NOT NULL DEFAULT 0.00,
    tax_deduction DECIMAL(15, 2) NOT NULL DEFAULT 0.00,
    effective_from DATE NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_salary_structures PRIMARY KEY (id),
    CONSTRAINT uk_salary_structures_employee UNIQUE (employee_id),
    CONSTRAINT fk_salary_structures_employee FOREIGN KEY (employee_id) REFERENCES employees (id)
);

CREATE TABLE attendance_logs (
    id BIGINT NOT NULL AUTO_INCREMENT,
    employee_id BIGINT NOT NULL,
    work_date DATE NOT NULL,
    status VARCHAR(30) NOT NULL,
    remarks VARCHAR(255),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_attendance_logs PRIMARY KEY (id),
    CONSTRAINT uk_attendance_emp_date UNIQUE (employee_id, work_date),
    CONSTRAINT fk_attendance_logs_employee FOREIGN KEY (employee_id) REFERENCES employees (id)
);

CREATE TABLE payroll_runs (
    id BIGINT NOT NULL AUTO_INCREMENT,
    pay_year INT NOT NULL,
    pay_month INT NOT NULL,
    status VARCHAR(30) NOT NULL,
    total_employees INT NOT NULL,
    total_net_pay DECIMAL(15, 2) NOT NULL,
    run_by VARCHAR(150) NOT NULL,
    run_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_payroll_runs PRIMARY KEY (id),
    CONSTRAINT uk_payroll_period UNIQUE (pay_year, pay_month)
);

CREATE TABLE payslips (
    id BIGINT NOT NULL AUTO_INCREMENT,
    payroll_run_id BIGINT NOT NULL,
    employee_id BIGINT NOT NULL,
    gross_pay DECIMAL(15, 2) NOT NULL,
    unpaid_deduction DECIMAL(15, 2) NOT NULL,
    tax_deduction DECIMAL(15, 2) NOT NULL,
    net_pay DECIMAL(15, 2) NOT NULL,
    working_days INT NOT NULL,
    unpaid_days DECIMAL(5, 2) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_payslips PRIMARY KEY (id),
    CONSTRAINT uk_payslip_run_emp UNIQUE (payroll_run_id, employee_id),
    CONSTRAINT fk_payslips_run FOREIGN KEY (payroll_run_id) REFERENCES payroll_runs (id),
    CONSTRAINT fk_payslips_employee FOREIGN KEY (employee_id) REFERENCES employees (id)
);
