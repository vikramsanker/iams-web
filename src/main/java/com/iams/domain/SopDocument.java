package com.iams.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** A controlled document (SOP, policy, work instruction...). Its file is in the newest revision. */
@Entity
@Table(name = "sop_document")
public class SopDocument extends BaseEntity {

    @Column(name = "doc_no", nullable = false, length = 40) private String docNo;
    @Column(nullable = false, length = 200) private String title;
    @Enumerated(EnumType.STRING) @Column(name = "doc_type", nullable = false, length = 20)
    private DocumentType type = DocumentType.SOP;
    /** Null means it applies to the whole organisation. */
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "department_id") private Department department;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "owner_id") private Employee owner;
    @Column(length = 1000) private String summary;
    @Column(name = "review_date") private LocalDate reviewDate;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20) private SopStatus status = SopStatus.ACTIVE;
    @Column(name = "created_at", nullable = false) private Instant createdAt;
    @Column(name = "updated_at", nullable = false) private Instant updatedAt;

    @OneToMany(mappedBy = "sop", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id DESC")
    private List<SopRevision> revisions = new ArrayList<>();

    /** The revision in use (the newest one). */
    public SopRevision getCurrent() {
        return revisions.isEmpty() ? null : revisions.get(0);
    }

    public boolean isReviewOverdue() {
        return status == SopStatus.ACTIVE && reviewDate != null && LocalDate.now().isAfter(reviewDate);
    }

    public String getDepartmentName() {
        return department == null ? "Organisation-wide" : department.getName();
    }

    public String getDocNo() { return docNo; }
    public void setDocNo(String docNo) { this.docNo = docNo; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public DocumentType getType() { return type; }
    public void setType(DocumentType type) { this.type = type; }
    public Department getDepartment() { return department; }
    public void setDepartment(Department department) { this.department = department; }
    public Employee getOwner() { return owner; }
    public void setOwner(Employee owner) { this.owner = owner; }
    public String getSummary() { return summary; }
    public void setSummary(String summary) { this.summary = summary; }
    public LocalDate getReviewDate() { return reviewDate; }
    public void setReviewDate(LocalDate reviewDate) { this.reviewDate = reviewDate; }
    public SopStatus getStatus() { return status; }
    public void setStatus(SopStatus status) { this.status = status; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
    public List<SopRevision> getRevisions() { return revisions; }
}
