package com.iams.domain;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.time.Instant;
import java.time.LocalDate;
import java.util.*;

@Entity
@Table(name = "finding_category")
public class FindingCategory extends BaseEntity {
    @NotBlank @Size(max = 30) @Column(nullable = false, length = 30)
    private String code;

    @NotBlank @Size(max = 200) @Column(nullable = false, length = 200)
    private String description;

    @NotNull @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20)
    private FindingType findingType;

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    @Min(1) @Max(365) @Column(name = "response_days")
    private Integer responseDays;

    public Integer getResponseDays() { return responseDays; }
    public void setResponseDays(Integer responseDays) { this.responseDays = responseDays; }
    /** Days allowed for the auditee's response; 30 when not set. */
    public int responseDaysOrDefault() { return responseDays == null ? 30 : responseDays; }

    public FindingType getFindingType() { return findingType; }
    public void setFindingType(FindingType findingType) { this.findingType = findingType; }

    public String toString() { return code + " - " + description; }
}
