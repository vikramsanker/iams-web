package com.iams.repo;

import com.iams.domain.AuditCycle;
import com.iams.domain.Department;
import com.iams.domain.Requirement;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RequirementRepository extends JpaRepository<Requirement, Long> {

    /** Requirements of a department that have not yet been assessed in the given audit cycle. */
    @Query("""
        select r from Requirement r join fetch r.clause cl join fetch cl.standard
        where r.department = :department
          and not exists (select 1 from ChecklistEntry c where c.requirement = r and c.cycle = :cycle)
        order by cl.standard.name, cl.clauseNo
        """)
    List<Requirement> findOpenForCycle(@Param("department") Department department, @Param("cycle") AuditCycle cycle);
}
