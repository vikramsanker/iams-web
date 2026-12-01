package com.iams.repo;

import com.iams.domain.AuditCycle;
import com.iams.domain.ChecklistEntry;
import com.iams.domain.Department;
import com.iams.domain.Requirement;
import com.iams.service.CountRow;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ChecklistEntryRepository extends JpaRepository<ChecklistEntry, Long> {

    List<ChecklistEntry> findByCycleAndDepartmentOrderByRecordedAt(AuditCycle cycle, Department department);

    boolean existsByRequirementAndCycle(Requirement requirement, AuditCycle cycle);

    @Query("""
        select new com.iams.service.CountRow(c.findingCategory.description, count(c)) from ChecklistEntry c
        where c.cycle = :cycle and c.department = :department
        group by c.findingCategory.description order by count(c) desc
        """)
    List<CountRow> countFindings(@Param("cycle") AuditCycle cycle, @Param("department") Department department);

    @Query("""
        select new com.iams.service.CountRow(c.findingCategory.description, count(c)) from ChecklistEntry c
        where c.department = :department
        group by c.findingCategory.description order by count(c) desc
        """)
    List<CountRow> countFindings(@Param("department") Department department);

    @Query("""
        select new com.iams.service.CountRow(c.findingCategory.description, count(c)) from ChecklistEntry c
        where c.cycle = :cycle
        group by c.findingCategory.description order by count(c) desc
        """)
    List<CountRow> countFindings(@Param("cycle") AuditCycle cycle);

    @Query("""
        select new com.iams.service.CountRow(c.findingCategory.description, count(c)) from ChecklistEntry c
        group by c.findingCategory.description order by count(c) desc
        """)
    List<CountRow> countFindingsAll();

    /** Rows of [cycle code, FindingType, count]. */
    @Query("""
        select c.cycle.code, c.findingCategory.findingType, count(c) from ChecklistEntry c
        group by c.cycle.code, c.findingCategory.findingType order by c.cycle.code
        """)
    List<Object[]> countByCycleAndType();

    @Query("""
        select new com.iams.service.CountRow(c.cycle.code, count(distinct c.auditor)) from ChecklistEntry c
        group by c.cycle.code order by c.cycle.code
        """)
    List<CountRow> countAuditorsPerCycle();
}
