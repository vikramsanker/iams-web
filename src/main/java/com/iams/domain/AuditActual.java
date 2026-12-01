package com.iams.domain;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.time.Instant;
import java.time.LocalDate;
import java.util.*;

@Entity
@Table(name = "audit_actual")
public class AuditActual extends BaseEntity {
    @OneToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "plan_id")
    private AuditPlan plan;

    @NotNull
    private LocalDate auditDate;

    @Size(max = 1000) @Column(length = 1000)
    private String comments;

    @NotNull @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "auditor_id")
    private Employee auditor;

    @NotNull @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20)
    private AuditStatus status = AuditStatus.NOT_STARTED;

    public AuditPlan getPlan() { return plan; }
    public void setPlan(AuditPlan plan) { this.plan = plan; }
    public LocalDate getAuditDate() { return auditDate; }
    public void setAuditDate(LocalDate auditDate) { this.auditDate = auditDate; }
    public String getComments() { return comments; }
    public void setComments(String comments) { this.comments = comments; }
    public Employee getAuditor() { return auditor; }
    public void setAuditor(Employee auditor) { this.auditor = auditor; }
    public AuditStatus getStatus() { return status; }
    public void setStatus(AuditStatus status) { this.status = status; }
}
