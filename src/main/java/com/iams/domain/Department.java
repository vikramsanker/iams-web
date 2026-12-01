package com.iams.domain;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.time.Instant;
import java.time.LocalDate;
import java.util.*;

@Entity
@Table(name = "department")
public class Department extends BaseEntity {
    @NotBlank @Size(max = 100) @Column(nullable = false, length = 100)
    private String name;

    @Size(max = 100) @Column(length = 100)
    private String division;

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDivision() { return division; }
    public void setDivision(String division) { this.division = division; }

    public String toString() { return name; }
}
