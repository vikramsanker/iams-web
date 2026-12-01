package com.iams.domain;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.time.Instant;
import java.time.LocalDate;
import java.util.*;

@Entity
@Table(name = "audit_plan")
public class AuditPlan extends BaseEntity {
    @NotNull @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "cycle_id")
    private AuditCycle cycle;

    @NotNull @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "standard_id")
    private AuditStandard standard;

    @NotNull @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "department_id")
    private Department department;

    @NotNull @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "auditor_id")
    private Employee auditor;

    @NotNull @Column(nullable = false)
    private LocalDate plannedDate;

    @Size(max = 1000) @Column(length = 1000)
    private String comments;

    @NotNull @Enumerated(EnumType.STRING) @Column(nullable = false, length = 25)
    private ExecuteStatus executeStatus = ExecuteStatus.PLANNED;

    public AuditCycle getCycle() { return cycle; }
    public void setCycle(AuditCycle cycle) { this.cycle = cycle; }
    public AuditStandard getStandard() { return standard; }
    public void setStandard(AuditStandard standard) { this.standard = standard; }
    public Department getDepartment() { return department; }
    public void setDepartment(Department department) { this.department = department; }
    public Employee getAuditor() { return auditor; }
    public void setAuditor(Employee auditor) { this.auditor = auditor; }
    public LocalDate getPlannedDate() { return plannedDate; }
    public void setPlannedDate(LocalDate plannedDate) { this.plannedDate = plannedDate; }
    public String getComments() { return comments; }
    public void setComments(String comments) { this.comments = comments; }
    public ExecuteStatus getExecuteStatus() { return executeStatus; }
    public void setExecuteStatus(ExecuteStatus executeStatus) { this.executeStatus = executeStatus; }
}
