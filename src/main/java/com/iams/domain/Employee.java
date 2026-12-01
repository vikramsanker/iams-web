package com.iams.domain;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.time.Instant;
import java.time.LocalDate;
import java.util.*;

@Entity
@Table(name = "employee")
public class Employee extends BaseEntity {
    @NotBlank @Size(max = 30) @Column(nullable = false, length = 30)
    private String empCode;

    @NotBlank @Size(max = 60) @Column(nullable = false, length = 60)
    private String firstName;

    @Size(max = 60) @Column(length = 60)
    private String middleName;

    @Size(max = 60) @Column(length = 60)
    private String lastName;

    @Email @Size(max = 150) @Column(length = 150)
    private String email;

    @Enumerated(EnumType.STRING) @Column(length = 10)
    private Gender gender;

    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "department_id")
    private Department department;

    @NotNull @Enumerated(EnumType.STRING) @Column(nullable = false, length = 10)
    private EmployeeStatus status = EmployeeStatus.ACTIVE;

    @Past
    private LocalDate dateOfBirth;

    public String getEmpCode() { return empCode; }
    public void setEmpCode(String empCode) { this.empCode = empCode; }
    public String getFirstName() { return firstName; }
    public void setFirstName(String firstName) { this.firstName = firstName; }
    public String getMiddleName() { return middleName; }
    public void setMiddleName(String middleName) { this.middleName = middleName; }
    public String getLastName() { return lastName; }
    public void setLastName(String lastName) { this.lastName = lastName; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public Gender getGender() { return gender; }
    public void setGender(Gender gender) { this.gender = gender; }
    public Department getDepartment() { return department; }
    public void setDepartment(Department department) { this.department = department; }
    public EmployeeStatus getStatus() { return status; }
    public void setStatus(EmployeeStatus status) { this.status = status; }
    public LocalDate getDateOfBirth() { return dateOfBirth; }
    public void setDateOfBirth(LocalDate dateOfBirth) { this.dateOfBirth = dateOfBirth; }

    public String getFullName() {
        StringBuilder sb = new StringBuilder(firstName == null ? "" : firstName);
        if (lastName != null && !lastName.isBlank()) sb.append(' ').append(lastName);
        return sb.toString();
    }
    public String toString() { return getFullName() + " (" + empCode + ")"; }
}
