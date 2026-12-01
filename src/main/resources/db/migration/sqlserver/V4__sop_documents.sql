-- Controlled documents (SOPs, policies, work instructions) and their revisions.

CREATE TABLE sop_document (
    id BIGINT IDENTITY(1,1) NOT NULL,
    doc_no NVARCHAR(40) NOT NULL,
    title NVARCHAR(200) NOT NULL,
    doc_type VARCHAR(20) NOT NULL,
    department_id BIGINT NULL,
    owner_id BIGINT NULL,
    summary NVARCHAR(1000) NULL,
    review_date DATE NULL,
    status VARCHAR(20) NOT NULL,
    created_at DATETIME2(3) NOT NULL,
    updated_at DATETIME2(3) NOT NULL,
    CONSTRAINT pk_sop_document PRIMARY KEY (id),
    CONSTRAINT uq_sop_document_no UNIQUE (doc_no),
    CONSTRAINT fk_sop_document_department FOREIGN KEY (department_id) REFERENCES department (id),
    CONSTRAINT fk_sop_document_owner FOREIGN KEY (owner_id) REFERENCES employee (id)
);

CREATE TABLE sop_revision (
    id BIGINT IDENTITY(1,1) NOT NULL,
    sop_id BIGINT NOT NULL,
    revision NVARCHAR(20) NOT NULL,
    effective_date DATE NOT NULL,
    change_note NVARCHAR(1000) NULL,
    file_name NVARCHAR(255) NOT NULL,
    content_type VARCHAR(100) NOT NULL,
    size_bytes BIGINT NOT NULL,
    uploaded_by NVARCHAR(150) NOT NULL,
    uploaded_at DATETIME2(3) NOT NULL,
    content_id BIGINT NOT NULL,
    CONSTRAINT pk_sop_revision PRIMARY KEY (id),
    CONSTRAINT uq_sop_revision UNIQUE (sop_id, revision),
    CONSTRAINT fk_sop_revision_sop FOREIGN KEY (sop_id) REFERENCES sop_document (id) ON DELETE CASCADE,
    CONSTRAINT fk_sop_revision_content FOREIGN KEY (content_id) REFERENCES file_content (id)
);

CREATE INDEX ix_sop_document_department ON sop_document(department_id);
CREATE INDEX ix_sop_revision_sop ON sop_revision(sop_id);
