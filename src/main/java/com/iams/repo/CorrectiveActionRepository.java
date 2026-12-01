package com.iams.repo;

import com.iams.domain.AuditCycle;
import com.iams.domain.CarStatus;
import com.iams.domain.ChecklistEntry;
import com.iams.domain.CorrectiveAction;
import com.iams.domain.Department;
import com.iams.domain.Employee;
import com.iams.service.CountRow;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CorrectiveActionRepository extends JpaRepository<CorrectiveAction, Long> {

    Optional<CorrectiveAction> findByEntry(ChecklistEntry entry);

    List<CorrectiveAction> findByCycleAndDepartmentAndAuditorAndStatus(
            AuditCycle cycle, Department department, Employee auditor, CarStatus status);

    List<CorrectiveAction> findByCycleAndDepartment(AuditCycle cycle, Department department);

    @Query("select max(c.carNo) from CorrectiveAction c where c.carNo like concat(:prefix, '%')")
    String findMaxNumber(@Param("prefix") String prefix);

    /** What is waiting for this person to act on. */
    @Query("""
        select c from CorrectiveAction c
        where (c.auditee = :emp and c.status in (com.iams.domain.CarStatus.RAISED, com.iams.domain.CarStatus.ACTION_IN_PROGRESS))
           or (c.auditor = :emp and c.status in (com.iams.domain.CarStatus.RESPONSE_SUBMITTED, com.iams.domain.CarStatus.EVIDENCE_SUBMITTED))
        order by c.updatedAt asc
        """)
    List<CorrectiveAction> findWaitingFor(@Param("emp") Employee employee);

    @Query("""
        select count(c) from CorrectiveAction c
        where (c.auditee = :emp and c.status in (com.iams.domain.CarStatus.RAISED, com.iams.domain.CarStatus.ACTION_IN_PROGRESS))
           or (c.auditor = :emp and c.status in (com.iams.domain.CarStatus.RESPONSE_SUBMITTED, com.iams.domain.CarStatus.EVIDENCE_SUBMITTED))
        """)
    long countWaitingFor(@Param("emp") Employee employee);

    /** Everything this person is involved in (drafts only for the auditor who raised them). */
    @Query("""
        select c from CorrectiveAction c
        where (c.auditee = :emp and c.status <> com.iams.domain.CarStatus.DRAFT) or c.auditor = :emp
        order by c.updatedAt desc
        """)
    List<CorrectiveAction> findInvolving(@Param("emp") Employee employee);

    List<CorrectiveAction> findByStatusInOrderByCarNoDesc(Collection<CarStatus> statuses);

    /** Rows of [CarStatus, count]. */
    @Query("select c.status, count(c) from CorrectiveAction c group by c.status")
    List<Object[]> countByStatus();

    @Query("""
        select new com.iams.service.CountRow(c.department.name, count(c)) from CorrectiveAction c
        where c.status in :statuses group by c.department.name order by count(c) desc
        """)
    List<CountRow> countByDepartment(@Param("statuses") Collection<CarStatus> statuses);
}
