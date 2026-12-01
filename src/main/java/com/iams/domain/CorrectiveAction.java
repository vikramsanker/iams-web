package com.iams.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * A nonconformity raised from a non-compliant checklist finding, and the corrective action that
 * closes it: auditee response (root cause, correction, corrective action, target date), auditor
 * review, closure evidence and verification.
 */
@Entity
@Table(name = "corrective_action")
public class CorrectiveAction extends BaseEntity {

    @Column(name = "car_no", nullable = false, length = 30)
    private String carNo;

    @OneToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "checklist_entry_id")
    private ChecklistEntry entry;

    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "cycle_id")
    private AuditCycle cycle;

    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "department_id")
    private Department department;

    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "finding_category_id")
    private FindingCategory findingCategory;

    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "auditor_id")
    private Employee auditor;

    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "auditee_id")
    private Employee auditee;

    @Column(nullable = false, length = 4000)
    private String statement;

    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 25)
    private CarStatus status = CarStatus.DRAFT;

    private LocalDate raisedDate;
    private LocalDate responseDue;

    @Column(length = 4000) private String rootCause;
    @Column(length = 4000) private String correction;
    @Column(length = 4000) private String correctiveActionPlan;
    private LocalDate targetDate;
    @Column(length = 4000) private String evidenceSummary;

    private LocalDate closedDate;
    @Column(nullable = false) private Instant createdAt;
    @Column(nullable = false) private Instant updatedAt;

    @OneToMany(mappedBy = "action", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("at")
    private List<CarEvent> events = new ArrayList<>();

    @OneToMany(mappedBy = "action", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("uploadedAt")
    private List<CarAttachment> attachments = new ArrayList<>();

    /** Overdue: response not in by its due date, or actions not evidenced by the target date. */
    public boolean isOverdue() {
        LocalDate today = LocalDate.now();
        if (status == CarStatus.RAISED && responseDue != null) return today.isAfter(responseDue);
        if (status == CarStatus.ACTION_IN_PROGRESS && targetDate != null) return today.isAfter(targetDate);
        return false;
    }

    /** The date the current step is due, if any. */
    public LocalDate getCurrentDue() {
        if (status == CarStatus.RAISED) return responseDue;
        if (status == CarStatus.ACTION_IN_PROGRESS) return targetDate;
        return null;
    }

    public String getCarNo() { return carNo; }
    public void setCarNo(String carNo) { this.carNo = carNo; }
    public ChecklistEntry getEntry() { return entry; }
    public void setEntry(ChecklistEntry entry) { this.entry = entry; }
    public AuditCycle getCycle() { return cycle; }
    public void setCycle(AuditCycle cycle) { this.cycle = cycle; }
    public Department getDepartment() { return department; }
    public void setDepartment(Department department) { this.department = department; }
    public FindingCategory getFindingCategory() { return findingCategory; }
    public void setFindingCategory(FindingCategory findingCategory) { this.findingCategory = findingCategory; }
    public Employee getAuditor() { return auditor; }
    public void setAuditor(Employee auditor) { this.auditor = auditor; }
    public Employee getAuditee() { return auditee; }
    public void setAuditee(Employee auditee) { this.auditee = auditee; }
    public String getStatement() { return statement; }
    public void setStatement(String statement) { this.statement = statement; }
    public CarStatus getStatus() { return status; }
    public void setStatus(CarStatus status) { this.status = status; }
    public LocalDate getRaisedDate() { return raisedDate; }
    public void setRaisedDate(LocalDate raisedDate) { this.raisedDate = raisedDate; }
    public LocalDate getResponseDue() { return responseDue; }
    public void setResponseDue(LocalDate responseDue) { this.responseDue = responseDue; }
    public String getRootCause() { return rootCause; }
    public void setRootCause(String rootCause) { this.rootCause = rootCause; }
    public String getCorrection() { return correction; }
    public void setCorrection(String correction) { this.correction = correction; }
    public String getCorrectiveActionPlan() { return correctiveActionPlan; }
    public void setCorrectiveActionPlan(String v) { this.correctiveActionPlan = v; }
    public LocalDate getTargetDate() { return targetDate; }
    public void setTargetDate(LocalDate targetDate) { this.targetDate = targetDate; }
    public String getEvidenceSummary() { return evidenceSummary; }
    public void setEvidenceSummary(String evidenceSummary) { this.evidenceSummary = evidenceSummary; }
    public LocalDate getClosedDate() { return closedDate; }
    public void setClosedDate(LocalDate closedDate) { this.closedDate = closedDate; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
    public List<CarEvent> getEvents() { return events; }
    public List<CarAttachment> getAttachments() { return attachments; }
}
