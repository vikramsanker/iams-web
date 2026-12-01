package com.iams.repo;

import com.iams.domain.AuditCycle;
import com.iams.domain.AuditPlan;
import com.iams.domain.Department;
import com.iams.domain.Employee;
import com.iams.domain.ExecuteStatus;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AuditPlanRepository extends JpaRepository<AuditPlan, Long> {

    List<AuditPlan> findByPlannedDateOrderByDepartmentName(LocalDate date);

    List<AuditPlan> findByPlannedDateBetweenAndExecuteStatusOrderByPlannedDate(LocalDate from, LocalDate to, ExecuteStatus status);

    List<AuditPlan> findByAuditorAndExecuteStatusInOrderByPlannedDate(Employee auditor, Collection<ExecuteStatus> statuses);

    List<AuditPlan> findByCycleOrderByPlannedDate(AuditCycle cycle);

    List<AuditPlan> findByExecuteStatusInOrderByPlannedDate(Collection<ExecuteStatus> statuses);

    List<AuditPlan> findByCycleAndDepartmentAndAuditorAndExecuteStatus(
            AuditCycle cycle, Department department, Employee auditor, ExecuteStatus status);

    @Query("select distinct p.cycle from AuditPlan p where p.auditor = :auditor and p.executeStatus = com.iams.domain.ExecuteStatus.PLANNED")
    List<AuditCycle> findOpenCyclesForAuditor(@Param("auditor") Employee auditor);

    @Query("""
        select distinct p.department from AuditPlan p
        where p.auditor = :auditor and p.cycle = :cycle and p.executeStatus = com.iams.domain.ExecuteStatus.PLANNED
        """)
    List<Department> findOpenDepartmentsForAuditor(@Param("auditor") Employee auditor, @Param("cycle") AuditCycle cycle);

    @Query("select distinct p.department from AuditPlan p where p.cycle = :cycle")
    List<Department> findDepartmentsInCycle(@Param("cycle") AuditCycle cycle);

    boolean existsByCycleAndDepartmentAndAuditor(AuditCycle cycle, Department department, Employee auditor);
}
