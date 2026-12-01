package com.iams.repo;

import com.iams.domain.AppRole;
import com.iams.domain.AppUser;
import com.iams.domain.Employee;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AppUserRepository extends JpaRepository<AppUser, Long> {
    Optional<AppUser> findByUsername(String username);
    boolean existsByEmployee(Employee employee);
    boolean existsByRole(AppRole role);
}
