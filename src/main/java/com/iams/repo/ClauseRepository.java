package com.iams.repo;

import com.iams.domain.Clause;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ClauseRepository extends JpaRepository<Clause, Long> {
    java.util.List<Clause> findByStandardOrderByClauseNo(com.iams.domain.AuditStandard standard);
}
