package com.iams.domain;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.time.Instant;
import java.time.LocalDate;
import java.util.*;

@Entity
@Table(name = "post_audit_status")
public class PostAuditStatus extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "cycle_id")
    private AuditCycle cycle;

    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "department_id")
    private Department department;

    private LocalDate circulatedDate;

    private LocalDate receivedDate;

    private LocalDate verifiedDate;

    @Size(max = 1000) @Column(length = 1000)
    private String effectiveness;

    @NotNull @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20)
    private CloseStatus closeStatus = CloseStatus.IN_PROGRESS;

    public AuditCycle getCycle() { return cycle; }
    public void setCycle(AuditCycle cycle) { this.cycle = cycle; }
    public Department getDepartment() { return department; }
    public void setDepartment(Department department) { this.department = department; }
    public LocalDate getCirculatedDate() { return circulatedDate; }
    public void setCirculatedDate(LocalDate circulatedDate) { this.circulatedDate = circulatedDate; }
    public LocalDate getReceivedDate() { return receivedDate; }
    public void setReceivedDate(LocalDate receivedDate) { this.receivedDate = receivedDate; }
    public LocalDate getVerifiedDate() { return verifiedDate; }
    public void setVerifiedDate(LocalDate verifiedDate) { this.verifiedDate = verifiedDate; }
    public String getEffectiveness() { return effectiveness; }
    public void setEffectiveness(String effectiveness) { this.effectiveness = effectiveness; }
    public CloseStatus getCloseStatus() { return closeStatus; }
    public void setCloseStatus(CloseStatus closeStatus) { this.closeStatus = closeStatus; }
}
