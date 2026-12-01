package com.iams.domain;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.time.Instant;
import java.time.LocalDate;
import java.util.*;

@Entity
@Table(name = "app_role")
public class AppRole extends BaseEntity {
    @NotBlank @Size(max = 60) @Column(nullable = false, length = 60)
    private String name;

    @ElementCollection(fetch = FetchType.EAGER) @CollectionTable(name = "role_permission", joinColumns = @JoinColumn(name = "role_id")) @Column(name = "permission", length = 40) @Enumerated(EnumType.STRING)
    private Set<Permission> permissions = new HashSet<>();

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public Set<Permission> getPermissions() { return permissions; }
    public void setPermissions(Set<Permission> permissions) { this.permissions = permissions; }

    public String toString() { return name; }
}
