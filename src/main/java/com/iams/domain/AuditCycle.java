package com.iams.domain;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.time.Instant;
import java.time.LocalDate;
import java.util.*;

@Entity
@Table(name = "audit_cycle")
public class AuditCycle extends BaseEntity {
    @NotBlank @Size(max = 50) @Column(nullable = false, length = 50)
    private String code;

    @Size(max = 200) @Column(length = 200)
    private String description;

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String toString() { return code; }
}
