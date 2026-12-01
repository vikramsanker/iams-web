package com.iams.repo;

import com.iams.domain.Employee;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EmployeeRepository extends JpaRepository<Employee, Long> {
    java.util.List<Employee> findByStatusOrderByFirstName(com.iams.domain.EmployeeStatus status);
}
