package com.iams.domain;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.time.Instant;
import java.time.LocalDate;
import java.util.*;

@Entity
@Table(name = "audit_standard")
public class AuditStandard extends BaseEntity {
    @NotBlank @Size(max = 100) @Column(nullable = false, length = 100)
    private String name;

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String toString() { return name; }
}
