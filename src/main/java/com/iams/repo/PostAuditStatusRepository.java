package com.iams.repo;

import com.iams.domain.AuditCycle;
import com.iams.domain.Department;
import com.iams.domain.PostAuditStatus;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PostAuditStatusRepository extends JpaRepository<PostAuditStatus, Long> {
    Optional<PostAuditStatus> findByCycleAndDepartment(AuditCycle cycle, Department department);
}
