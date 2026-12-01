package com.iams.domain;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.time.Instant;
import java.time.LocalDate;
import java.util.*;

@Entity
@Table(name = "clause")
public class Clause extends BaseEntity {
    @NotNull @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "standard_id")
    private AuditStandard standard;

    @NotBlank @Size(max = 30) @Column(nullable = false, length = 30)
    private String clauseNo;

    @Size(max = 4000) @Column(length = 4000)
    private String content;

    public AuditStandard getStandard() { return standard; }
    public void setStandard(AuditStandard standard) { this.standard = standard; }
    public String getClauseNo() { return clauseNo; }
    public void setClauseNo(String clauseNo) { this.clauseNo = clauseNo; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }

    public String toString() { return (standard == null ? "" : standard.getName() + " ") + clauseNo; }
}
