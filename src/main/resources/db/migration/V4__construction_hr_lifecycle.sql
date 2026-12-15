-- Module 10: Construction HR Lifecycle (Recruitment, Admin Documents, Support & Accommodation, Relieve / F&F)
-- Standard SQL compatible with both MySQL 8 and H2 (MODE=MySQL).

CREATE TABLE recruitment_requests (
    id BIGINT NOT NULL AUTO_INCREMENT,
    request_code VARCHAR(50) NOT NULL,
    department_id BIGINT NOT NULL,
    position_title VARCHAR(150) NOT NULL,
    headcount INT NOT NULL,
    status VARCHAR(30) NOT NULL,
    requested_by VARCHAR(150) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_recruitment_requests PRIMARY KEY (id),
    CONSTRAINT uk_recruitment_requests_code UNIQUE (request_code),
    CONSTRAINT fk_recruitment_requests_dept FOREIGN KEY (department_id) REFERENCES departments (id)
);

CREATE TABLE candidates (
    id BIGINT NOT NULL AUTO_INCREMENT,
    recruitment_request_id BIGINT NOT NULL,
    full_name VARCHAR(150) NOT NULL,
    email VARCHAR(150) NOT NULL,
    phone VARCHAR(50),
    skills VARCHAR(500),
    stage VARCHAR(30) NOT NULL,
    offer_salary DECIMAL(15, 2) NULL,
    interview_notes VARCHAR(1000),
    hired_employee_id BIGINT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_candidates PRIMARY KEY (id),
    CONSTRAINT fk_candidates_request FOREIGN KEY (recruitment_request_id) REFERENCES recruitment_requests (id),
    CONSTRAINT fk_candidates_hired_emp FOREIGN KEY (hired_employee_id) REFERENCES employees (id)
);

CREATE TABLE company_documents (
    id BIGINT NOT NULL AUTO_INCREMENT,
    doc_code VARCHAR(50) NOT NULL,
    title VARCHAR(200) NOT NULL,
    category VARCHAR(30) NOT NULL,
    employee_id BIGINT NULL,
    reference_url VARCHAR(500) NOT NULL,
    transmitted_to VARCHAR(200),
    uploaded_by VARCHAR(150) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_company_documents PRIMARY KEY (id),
    CONSTRAINT uk_company_documents_code UNIQUE (doc_code),
    CONSTRAINT fk_company_documents_emp FOREIGN KEY (employee_id) REFERENCES employees (id)
);

CREATE TABLE relieve_requests (
    id BIGINT NOT NULL AUTO_INCREMENT,
    employee_id BIGINT NOT NULL,
    last_working_date DATE NOT NULL,
    reason VARCHAR(500) NOT NULL,
    status VARCHAR(30) NOT NULL,
    fnf_amount DECIMAL(15, 2) NULL,
    remarks VARCHAR(500),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_relieve_requests PRIMARY KEY (id),
    CONSTRAINT fk_relieve_requests_emp FOREIGN KEY (employee_id) REFERENCES employees (id)
);

CREATE TABLE department_nocs (
    id BIGINT NOT NULL AUTO_INCREMENT,
    relieve_request_id BIGINT NOT NULL,
    department_name VARCHAR(100) NOT NULL,
    cleared BOOLEAN NOT NULL DEFAULT FALSE,
    cleared_by VARCHAR(150),
    remarks VARCHAR(500),
    cleared_at TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_department_nocs PRIMARY KEY (id),
    CONSTRAINT fk_department_nocs_relieve FOREIGN KEY (relieve_request_id) REFERENCES relieve_requests (id)
);

CREATE TABLE support_accommodations (
    id BIGINT NOT NULL AUTO_INCREMENT,
    employee_id BIGINT NOT NULL,
    request_type VARCHAR(30) NOT NULL,
    details VARCHAR(500) NOT NULL,
    status VARCHAR(30) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_support_accommodations PRIMARY KEY (id),
    CONSTRAINT fk_support_accommodations_emp FOREIGN KEY (employee_id) REFERENCES employees (id)
);
