-- Nonconformities raised from audit findings, and their corrective actions.

CREATE TABLE file_content (
    id BIGINT IDENTITY(1,1) NOT NULL,
    data VARBINARY(MAX) NOT NULL,
    CONSTRAINT pk_file_content PRIMARY KEY (id)
);

CREATE TABLE corrective_action (
    id BIGINT IDENTITY(1,1) NOT NULL,
    car_no VARCHAR(30) NOT NULL,
    checklist_entry_id BIGINT NOT NULL,
    cycle_id BIGINT NOT NULL,
    department_id BIGINT NOT NULL,
    finding_category_id BIGINT NOT NULL,
    auditor_id BIGINT NOT NULL,
    auditee_id BIGINT NOT NULL,
    statement NVARCHAR(4000) NOT NULL,
    status VARCHAR(25) NOT NULL,
    raised_date DATE NULL,
    response_due DATE NULL,
    root_cause NVARCHAR(4000) NULL,
    correction NVARCHAR(4000) NULL,
    corrective_action_plan NVARCHAR(4000) NULL,
    target_date DATE NULL,
    evidence_summary NVARCHAR(4000) NULL,
    closed_date DATE NULL,
    created_at DATETIME2(3) NOT NULL,
    updated_at DATETIME2(3) NOT NULL,
    CONSTRAINT pk_corrective_action PRIMARY KEY (id),
    CONSTRAINT uq_corrective_action_no UNIQUE (car_no),
    CONSTRAINT uq_corrective_action_entry UNIQUE (checklist_entry_id),
    CONSTRAINT fk_corrective_action_entry FOREIGN KEY (checklist_entry_id) REFERENCES checklist_entry (id),
    CONSTRAINT fk_corrective_action_cycle FOREIGN KEY (cycle_id) REFERENCES audit_cycle (id),
    CONSTRAINT fk_corrective_action_department FOREIGN KEY (department_id) REFERENCES department (id),
    CONSTRAINT fk_corrective_action_category FOREIGN KEY (finding_category_id) REFERENCES finding_category (id),
    CONSTRAINT fk_corrective_action_auditor FOREIGN KEY (auditor_id) REFERENCES employee (id),
    CONSTRAINT fk_corrective_action_auditee FOREIGN KEY (auditee_id) REFERENCES employee (id)
);

CREATE TABLE car_event (
    id BIGINT IDENTITY(1,1) NOT NULL,
    action_id BIGINT NOT NULL,
    event_at DATETIME2(3) NOT NULL,
    actor NVARCHAR(150) NOT NULL,
    event_type VARCHAR(40) NOT NULL,
    to_status VARCHAR(25) NULL,
    comment NVARCHAR(2000) NULL,
    CONSTRAINT pk_car_event PRIMARY KEY (id),
    CONSTRAINT fk_car_event_action FOREIGN KEY (action_id) REFERENCES corrective_action (id) ON DELETE CASCADE
);

CREATE TABLE car_attachment (
    id BIGINT IDENTITY(1,1) NOT NULL,
    action_id BIGINT NOT NULL,
    file_name NVARCHAR(255) NOT NULL,
    content_type VARCHAR(100) NOT NULL,
    size_bytes BIGINT NOT NULL,
    uploaded_by NVARCHAR(150) NOT NULL,
    uploaded_at DATETIME2(3) NOT NULL,
    submitted BIT DEFAULT 0 NOT NULL,
    content_id BIGINT NOT NULL,
    CONSTRAINT pk_car_attachment PRIMARY KEY (id),
    CONSTRAINT fk_car_attachment_action FOREIGN KEY (action_id) REFERENCES corrective_action (id) ON DELETE CASCADE,
    CONSTRAINT fk_car_attachment_content FOREIGN KEY (content_id) REFERENCES file_content (id)
);

CREATE INDEX ix_corrective_action_status ON corrective_action(status);
CREATE INDEX ix_corrective_action_auditee ON corrective_action(auditee_id);
CREATE INDEX ix_corrective_action_auditor ON corrective_action(auditor_id);
CREATE INDEX ix_corrective_action_department ON corrective_action(department_id);
CREATE INDEX ix_car_event_action ON car_event(action_id);
CREATE INDEX ix_car_attachment_action ON car_attachment(action_id);

-- Days the auditee has to respond to a nonconformity of this category (default 30).
ALTER TABLE finding_category ADD response_days INT NULL;
