package com.iams.repo;

import com.iams.domain.AuditActual;
import com.iams.domain.AuditPlan;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AuditActualRepository extends JpaRepository<AuditActual, Long> {
    Optional<AuditActual> findByPlan(AuditPlan plan);
}
