package com.iams.domain;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.time.Instant;
import java.time.LocalDate;
import java.util.*;

@Entity
@Table(name = "checklist_entry")
public class ChecklistEntry extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "requirement_id")
    private Requirement requirement;

    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "cycle_id")
    private AuditCycle cycle;

    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "department_id")
    private Department department;

    @NotNull
    private LocalDate auditStart;

    @NotNull
    private LocalDate auditEnd;

    @Size(max = 4000) @Column(length = 4000)
    private String comments;

    @Size(max = 4000) @Column(length = 4000)
    private String objectiveEvidence;

    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "auditor_id")
    private Employee auditor;

    @NotNull @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "auditee_id")
    private Employee auditee;

    @NotNull @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "finding_category_id")
    private FindingCategory findingCategory;

    @Column(nullable = false)
    private Instant recordedAt;

    public Requirement getRequirement() { return requirement; }
    public void setRequirement(Requirement requirement) { this.requirement = requirement; }
    public AuditCycle getCycle() { return cycle; }
    public void setCycle(AuditCycle cycle) { this.cycle = cycle; }
    public Department getDepartment() { return department; }
    public void setDepartment(Department department) { this.department = department; }
    public LocalDate getAuditStart() { return auditStart; }
    public void setAuditStart(LocalDate auditStart) { this.auditStart = auditStart; }
    public LocalDate getAuditEnd() { return auditEnd; }
    public void setAuditEnd(LocalDate auditEnd) { this.auditEnd = auditEnd; }
    public String getComments() { return comments; }
    public void setComments(String comments) { this.comments = comments; }
    public String getObjectiveEvidence() { return objectiveEvidence; }
    public void setObjectiveEvidence(String objectiveEvidence) { this.objectiveEvidence = objectiveEvidence; }
    public Employee getAuditor() { return auditor; }
    public void setAuditor(Employee auditor) { this.auditor = auditor; }
    public Employee getAuditee() { return auditee; }
    public void setAuditee(Employee auditee) { this.auditee = auditee; }
    public FindingCategory getFindingCategory() { return findingCategory; }
    public void setFindingCategory(FindingCategory findingCategory) { this.findingCategory = findingCategory; }
    public Instant getRecordedAt() { return recordedAt; }
    public void setRecordedAt(Instant recordedAt) { this.recordedAt = recordedAt; }
}
