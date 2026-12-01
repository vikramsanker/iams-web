package com.iams.domain;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.time.Instant;
import java.time.LocalDate;
import java.util.*;

@Entity
@Table(name = "requirement")
public class Requirement extends BaseEntity {
    @NotNull @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "clause_id")
    private Clause clause;

    @NotNull @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "department_id")
    private Department department;

    @Size(max = 200) @Column(length = 200)
    private String subheader;

    @NotBlank @Size(max = 4000) @Column(nullable = false, length = 4000)
    private String requirementText;

    @Size(max = 4000) @Column(length = 4000)
    private String objectiveEvidence;

    public Clause getClause() { return clause; }
    public void setClause(Clause clause) { this.clause = clause; }
    public Department getDepartment() { return department; }
    public void setDepartment(Department department) { this.department = department; }
    public String getSubheader() { return subheader; }
    public void setSubheader(String subheader) { this.subheader = subheader; }
    public String getRequirementText() { return requirementText; }
    public void setRequirementText(String requirementText) { this.requirementText = requirementText; }
    public String getObjectiveEvidence() { return objectiveEvidence; }
    public void setObjectiveEvidence(String objectiveEvidence) { this.objectiveEvidence = objectiveEvidence; }
}
