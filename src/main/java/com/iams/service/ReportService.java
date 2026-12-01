package com.iams.service;

import com.iams.domain.*;
import com.iams.repo.*;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class ReportService {

    private final AuditPlanRepository plans;
    private final AuditActualRepository actuals;
    private final PostAuditStatusRepository postStatuses;
    private final ChecklistEntryRepository entries;

    public ReportService(AuditPlanRepository plans, AuditActualRepository actuals,
                         PostAuditStatusRepository postStatuses, ChecklistEntryRepository entries) {
        this.plans = plans;
        this.actuals = actuals;
        this.postStatuses = postStatuses;
        this.entries = entries;
    }

    /** One line per audit plan in a cycle, with what actually happened and the follow-up status. */
    public record StatusLine(Long planId, String cycle, String standard, String department, String plannedAuditor,
                             java.time.LocalDate plannedDate, String plannedStatus, java.time.LocalDate actualDate,
                             String actualAuditor, String actualStatus, java.time.LocalDate circulated,
                             java.time.LocalDate received, java.time.LocalDate verified, String effectiveness,
                             String closure) {}

    public List<StatusLine> statusForCycle(AuditCycle cycle) {
        List<StatusLine> lines = new ArrayList<>();
        for (AuditPlan p : plans.findByCycleOrderByPlannedDate(cycle)) {
            AuditActual a = actuals.findByPlan(p).orElse(null);
            PostAuditStatus s = postStatuses.findByCycleAndDepartment(cycle, p.getDepartment()).orElse(null);
            lines.add(new StatusLine(p.getId(), cycle.getCode(), p.getStandard().getName(), p.getDepartment().getName(),
                    p.getAuditor().getFullName(), p.getPlannedDate(), p.getExecuteStatus().getLabel(),
                    a == null ? null : a.getAuditDate(), a == null ? null : a.getAuditor().getFullName(),
                    a == null ? null : a.getStatus().getLabel(),
                    s == null ? null : s.getCirculatedDate(), s == null ? null : s.getReceivedDate(),
                    s == null ? null : s.getVerifiedDate(), s == null ? null : s.getEffectiveness(),
                    s == null ? null : s.getCloseStatus().getLabel()));
        }
        return lines;
    }

    public record ComplianceRate(String cycle, long compliant, long nonCompliant) {
        public long total() { return compliant + nonCompliant; }
        public long compliantPercent() { return total() == 0 ? 0 : Math.round(compliant * 100.0 / total()); }
    }

    public List<ComplianceRate> complianceByCycle() {
        Map<String, long[]> byCycle = new LinkedHashMap<>();
        for (Object[] row : entries.countByCycleAndType()) {
            long[] counts = byCycle.computeIfAbsent((String) row[0], k -> new long[2]);
            int idx = row[1] == FindingType.COMPLIANCE ? 0 : 1;
            counts[idx] += ((Number) row[2]).longValue();
        }
        List<ComplianceRate> out = new ArrayList<>();
        byCycle.forEach((cycle, c) -> out.add(new ComplianceRate(cycle, c[0], c[1])));
        return out;
    }

    public List<CountRow> findings(AuditCycle cycle, Department department) {
        return entries.countFindings(cycle, department);
    }

    public List<CountRow> findings(Department department) {
        return entries.countFindings(department);
    }

    public List<CountRow> findings(AuditCycle cycle) {
        return entries.countFindings(cycle);
    }

    public List<CountRow> findingsAll() {
        return entries.countFindingsAll();
    }

    public List<CountRow> auditorsPerCycle() {
        return entries.countAuditorsPerCycle();
    }

    public static long max(List<CountRow> rows) {
        return rows.stream().mapToLong(CountRow::count).max().orElse(0);
    }
}
