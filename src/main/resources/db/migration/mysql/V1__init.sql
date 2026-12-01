-- IAMS schema (mysql). Generated together with the other database versions; keep them in step.

CREATE TABLE department (
    id BIGINT NOT NULL AUTO_INCREMENT,
    name VARCHAR(100) NOT NULL,
    division VARCHAR(100) NULL,
    CONSTRAINT pk_department PRIMARY KEY (id),
    CONSTRAINT uq_department_name UNIQUE (name)
);

CREATE TABLE app_role (
    id BIGINT NOT NULL AUTO_INCREMENT,
    name VARCHAR(60) NOT NULL,
    CONSTRAINT pk_app_role PRIMARY KEY (id),
    CONSTRAINT uq_app_role_name UNIQUE (name)
);

CREATE TABLE role_permission (
    role_id BIGINT NOT NULL,
    permission VARCHAR(40) NOT NULL,
    CONSTRAINT pk_role_permission PRIMARY KEY (role_id, permission),
    CONSTRAINT fk_role_permission_role FOREIGN KEY (role_id) REFERENCES app_role (id) ON DELETE CASCADE
);

CREATE TABLE employee (
    id BIGINT NOT NULL AUTO_INCREMENT,
    emp_code VARCHAR(30) NOT NULL,
    first_name VARCHAR(60) NOT NULL,
    middle_name VARCHAR(60) NULL,
    last_name VARCHAR(60) NULL,
    email VARCHAR(150) NULL,
    gender VARCHAR(10) NULL,
    department_id BIGINT NULL,
    status VARCHAR(10) NOT NULL,
    date_of_birth DATE NULL,
    CONSTRAINT pk_employee PRIMARY KEY (id),
    CONSTRAINT uq_employee_code UNIQUE (emp_code),
    CONSTRAINT fk_employee_department FOREIGN KEY (department_id) REFERENCES department (id)
);

CREATE TABLE app_user (
    id BIGINT NOT NULL AUTO_INCREMENT,
    username VARCHAR(60) NOT NULL,
    employee_id BIGINT NULL,
    role_id BIGINT NOT NULL,
    password_hash VARCHAR(100) NOT NULL,
    enabled BOOLEAN DEFAULT FALSE NOT NULL,
    must_change_password BOOLEAN DEFAULT FALSE NOT NULL,
    failed_attempts INT DEFAULT 0 NOT NULL,
    locked_until DATETIME(3) NULL,
    last_login_at DATETIME(3) NULL,
    CONSTRAINT pk_app_user PRIMARY KEY (id),
    CONSTRAINT uq_app_user_username UNIQUE (username),
    CONSTRAINT fk_app_user_employee FOREIGN KEY (employee_id) REFERENCES employee (id),
    CONSTRAINT fk_app_user_role FOREIGN KEY (role_id) REFERENCES app_role (id)
);

CREATE TABLE client (
    id BIGINT NOT NULL AUTO_INCREMENT,
    code VARCHAR(30) NOT NULL,
    name VARCHAR(150) NOT NULL,
    contact_name VARCHAR(100) NULL,
    internal_contact_id BIGINT NULL,
    address VARCHAR(400) NULL,
    postal_code VARCHAR(20) NULL,
    country VARCHAR(80) NULL,
    CONSTRAINT pk_client PRIMARY KEY (id),
    CONSTRAINT uq_client_code UNIQUE (code),
    CONSTRAINT fk_client_internal_contact FOREIGN KEY (internal_contact_id) REFERENCES employee (id)
);

CREATE TABLE audit_standard (
    id BIGINT NOT NULL AUTO_INCREMENT,
    name VARCHAR(100) NOT NULL,
    CONSTRAINT pk_audit_standard PRIMARY KEY (id),
    CONSTRAINT uq_audit_standard_name UNIQUE (name)
);

CREATE TABLE clause (
    id BIGINT NOT NULL AUTO_INCREMENT,
    standard_id BIGINT NOT NULL,
    clause_no VARCHAR(30) NOT NULL,
    content TEXT NULL,
    CONSTRAINT pk_clause PRIMARY KEY (id),
    CONSTRAINT uq_clause UNIQUE (standard_id, clause_no),
    CONSTRAINT fk_clause_standard FOREIGN KEY (standard_id) REFERENCES audit_standard (id)
);

CREATE TABLE requirement (
    id BIGINT NOT NULL AUTO_INCREMENT,
    clause_id BIGINT NOT NULL,
    department_id BIGINT NOT NULL,
    subheader VARCHAR(200) NULL,
    requirement_text TEXT NOT NULL,
    objective_evidence TEXT NULL,
    CONSTRAINT pk_requirement PRIMARY KEY (id),
    CONSTRAINT fk_requirement_clause FOREIGN KEY (clause_id) REFERENCES clause (id),
    CONSTRAINT fk_requirement_department FOREIGN KEY (department_id) REFERENCES department (id)
);

CREATE TABLE finding_category (
    id BIGINT NOT NULL AUTO_INCREMENT,
    code VARCHAR(30) NOT NULL,
    description VARCHAR(200) NOT NULL,
    finding_type VARCHAR(20) NOT NULL,
    CONSTRAINT pk_finding_category PRIMARY KEY (id),
    CONSTRAINT uq_finding_category_code UNIQUE (code)
);

CREATE TABLE audit_cycle (
    id BIGINT NOT NULL AUTO_INCREMENT,
    code VARCHAR(50) NOT NULL,
    description VARCHAR(200) NULL,
    CONSTRAINT pk_audit_cycle PRIMARY KEY (id),
    CONSTRAINT uq_audit_cycle_code UNIQUE (code)
);

CREATE TABLE audit_plan (
    id BIGINT NOT NULL AUTO_INCREMENT,
    cycle_id BIGINT NOT NULL,
    standard_id BIGINT NOT NULL,
    department_id BIGINT NOT NULL,
    auditor_id BIGINT NOT NULL,
    planned_date DATE NOT NULL,
    comments VARCHAR(1000) NULL,
    execute_status VARCHAR(25) NOT NULL,
    CONSTRAINT pk_audit_plan PRIMARY KEY (id),
    CONSTRAINT fk_audit_plan_cycle FOREIGN KEY (cycle_id) REFERENCES audit_cycle (id),
    CONSTRAINT fk_audit_plan_standard FOREIGN KEY (standard_id) REFERENCES audit_standard (id),
    CONSTRAINT fk_audit_plan_department FOREIGN KEY (department_id) REFERENCES department (id),
    CONSTRAINT fk_audit_plan_auditor FOREIGN KEY (auditor_id) REFERENCES employee (id)
);

CREATE TABLE audit_actual (
    id BIGINT NOT NULL AUTO_INCREMENT,
    plan_id BIGINT NOT NULL,
    audit_date DATE NOT NULL,
    comments VARCHAR(1000) NULL,
    auditor_id BIGINT NOT NULL,
    status VARCHAR(20) NOT NULL,
    CONSTRAINT pk_audit_actual PRIMARY KEY (id),
    CONSTRAINT uq_audit_actual_plan UNIQUE (plan_id),
    CONSTRAINT fk_audit_actual_plan FOREIGN KEY (plan_id) REFERENCES audit_plan (id),
    CONSTRAINT fk_audit_actual_auditor FOREIGN KEY (auditor_id) REFERENCES employee (id)
);

CREATE TABLE post_audit_status (
    id BIGINT NOT NULL AUTO_INCREMENT,
    cycle_id BIGINT NOT NULL,
    department_id BIGINT NOT NULL,
    circulated_date DATE NULL,
    received_date DATE NULL,
    verified_date DATE NULL,
    effectiveness VARCHAR(1000) NULL,
    close_status VARCHAR(20) NOT NULL,
    CONSTRAINT pk_post_audit_status PRIMARY KEY (id),
    CONSTRAINT uq_post_audit UNIQUE (cycle_id, department_id),
    CONSTRAINT fk_post_audit_status_cycle FOREIGN KEY (cycle_id) REFERENCES audit_cycle (id),
    CONSTRAINT fk_post_audit_status_department FOREIGN KEY (department_id) REFERENCES department (id)
);

CREATE TABLE checklist_entry (
    id BIGINT NOT NULL AUTO_INCREMENT,
    requirement_id BIGINT NOT NULL,
    cycle_id BIGINT NOT NULL,
    department_id BIGINT NOT NULL,
    audit_start DATE NOT NULL,
    audit_end DATE NOT NULL,
    comments TEXT NULL,
    objective_evidence TEXT NULL,
    auditor_id BIGINT NOT NULL,
    auditee_id BIGINT NOT NULL,
    finding_category_id BIGINT NOT NULL,
    recorded_at DATETIME(3) NOT NULL,
    CONSTRAINT pk_checklist_entry PRIMARY KEY (id),
    CONSTRAINT uq_checklist_requirement_cycle UNIQUE (requirement_id, cycle_id),
    CONSTRAINT fk_checklist_entry_requirement FOREIGN KEY (requirement_id) REFERENCES requirement (id),
    CONSTRAINT fk_checklist_entry_cycle FOREIGN KEY (cycle_id) REFERENCES audit_cycle (id),
    CONSTRAINT fk_checklist_entry_department FOREIGN KEY (department_id) REFERENCES department (id),
    CONSTRAINT fk_checklist_entry_auditor FOREIGN KEY (auditor_id) REFERENCES employee (id),
    CONSTRAINT fk_checklist_entry_auditee FOREIGN KEY (auditee_id) REFERENCES employee (id),
    CONSTRAINT fk_checklist_entry_finding_category FOREIGN KEY (finding_category_id) REFERENCES finding_category (id)
);

CREATE TABLE job_request (
    id BIGINT NOT NULL AUTO_INCREMENT,
    job_no VARCHAR(40) NOT NULL,
    client_id BIGINT NOT NULL,
    address VARCHAR(400) NULL,
    country VARCHAR(80) NULL,
    postal_code VARCHAR(20) NULL,
    contact_name VARCHAR(100) NULL,
    telephone VARCHAR(40) NULL,
    remarks VARCHAR(1000) NULL,
    ppe_required VARCHAR(400) NULL,
    requested_by_id BIGINT NULL,
    request_dates VARCHAR(200) NULL,
    ra_required BOOLEAN DEFAULT FALSE NOT NULL,
    safety_course_requirements VARCHAR(400) NULL,
    created_at DATETIME(3) NOT NULL,
    CONSTRAINT pk_job_request PRIMARY KEY (id),
    CONSTRAINT uq_job_request_no UNIQUE (job_no),
    CONSTRAINT fk_job_request_client FOREIGN KEY (client_id) REFERENCES client (id),
    CONSTRAINT fk_job_request_requested_by FOREIGN KEY (requested_by_id) REFERENCES employee (id)
);

CREATE TABLE job_request_item (
    id BIGINT NOT NULL AUTO_INCREMENT,
    job_request_id BIGINT NOT NULL,
    line_no INT DEFAULT 0 NOT NULL,
    instrument VARCHAR(200) NOT NULL,
    measuring_range VARCHAR(100) NULL,
    make VARCHAR(100) NULL,
    model VARCHAR(100) NULL,
    quantity INT DEFAULT 0 NOT NULL,
    cert_type VARCHAR(20) NULL,
    previous_cert VARCHAR(100) NULL,
    calibration_points VARCHAR(400) NULL,
    CONSTRAINT pk_job_request_item PRIMARY KEY (id),
    CONSTRAINT fk_job_request_item_job_request FOREIGN KEY (job_request_id) REFERENCES job_request (id) ON DELETE CASCADE
);

CREATE INDEX ix_employee_department_id ON employee(department_id);
CREATE INDEX ix_app_user_employee_id ON app_user(employee_id);
CREATE INDEX ix_app_user_role_id ON app_user(role_id);
CREATE INDEX ix_requirement_clause_id ON requirement(clause_id);
CREATE INDEX ix_requirement_department_id ON requirement(department_id);
CREATE INDEX ix_audit_plan_cycle_id ON audit_plan(cycle_id);
CREATE INDEX ix_audit_plan_department_id ON audit_plan(department_id);
CREATE INDEX ix_audit_plan_auditor_id ON audit_plan(auditor_id);
CREATE INDEX ix_audit_plan_planned_date ON audit_plan(planned_date);
CREATE INDEX ix_checklist_entry_cycle_id_department_id ON checklist_entry(cycle_id, department_id);
CREATE INDEX ix_checklist_entry_finding_category_id ON checklist_entry(finding_category_id);
CREATE INDEX ix_job_request_item_job_request_id ON job_request_item(job_request_id);
