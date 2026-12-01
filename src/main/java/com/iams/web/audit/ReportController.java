package com.iams.web.audit;

import com.iams.domain.AuditCycle;
import com.iams.domain.Department;
import com.iams.repo.AuditCycleRepository;
import com.iams.repo.AuditPlanRepository;
import com.iams.repo.DepartmentRepository;
import com.iams.service.CountRow;
import com.iams.service.ExcelExportService;
import com.iams.service.ReportService;
import com.iams.service.ReportService.StatusLine;
import com.iams.web.crud.Column;
import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;

@Controller
@RequestMapping("/reports")
public class ReportController {

    private final ReportService reports;
    private final AuditCycleRepository cycles;
    private final DepartmentRepository departments;
    private final AuditPlanRepository plans;
    private final ExcelExportService excel;

    public ReportController(ReportService reports, AuditCycleRepository cycles, DepartmentRepository departments,
                            AuditPlanRepository plans, ExcelExportService excel) {
        this.reports = reports;
        this.cycles = cycles;
        this.departments = departments;
        this.plans = plans;
        this.excel = excel;
    }

    public record Chart(String title, List<CountRow> rows, long max) {
        static Chart of(String title, List<CountRow> rows) {
            return new Chart(title, rows, ReportService.max(rows));
        }
    }

    @GetMapping
    public String index(@RequestParam(required = false) Long cycle, @RequestParam(required = false) Long department, Model model) {
        model.addAttribute("cycles", cycles.findAll(Sort.by(Sort.Direction.DESC, "code")));
        model.addAttribute("complianceRates", reports.complianceByCycle());
        model.addAttribute("auditorUsage", Chart.of("Auditors used per audit cycle", reports.auditorsPerCycle()));
        model.addAttribute("overall", Chart.of("All findings, all cycles and departments", reports.findingsAll()));

        AuditCycle c = cycle == null ? null : cycles.findById(cycle).orElse(null);
        if (c != null) {
            model.addAttribute("cycle", c);
            model.addAttribute("departments", plans.findDepartmentsInCycle(c));
            model.addAttribute("status", reports.statusForCycle(c));
            model.addAttribute("cycleFindings", Chart.of("Findings in " + c.getCode(), reports.findings(c)));
            Department d = department == null ? null : departments.findById(department).orElse(null);
            if (d != null) {
                model.addAttribute("department", d);
                model.addAttribute("deptCycleFindings", Chart.of("Findings: " + d.getName() + ", " + c.getCode(), reports.findings(c, d)));
                model.addAttribute("deptFindings", Chart.of("Findings: " + d.getName() + ", all cycles", reports.findings(d)));
            }
        }
        return "audit/reports";
    }

    @GetMapping("/status/export")
    public ResponseEntity<byte[]> exportStatus(@RequestParam Long cycle) {
        AuditCycle c = cycles.findById(cycle).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        List<Column<StatusLine>> columns = List.of(
            Column.<StatusLine>of("Plan ID", StatusLine::planId),
            Column.<StatusLine>of("Audit cycle", StatusLine::cycle),
            Column.<StatusLine>of("Standard", StatusLine::standard),
            Column.<StatusLine>of("Department", StatusLine::department),
            Column.<StatusLine>of("Planned auditor", StatusLine::plannedAuditor),
            Column.<StatusLine>of("Planned date", StatusLine::plannedDate),
            Column.<StatusLine>of("Plan status", StatusLine::plannedStatus),
            Column.<StatusLine>of("Actual date", StatusLine::actualDate),
            Column.<StatusLine>of("Actual auditor", StatusLine::actualAuditor),
            Column.<StatusLine>of("Audit status", StatusLine::actualStatus),
            Column.<StatusLine>of("Report circulated", StatusLine::circulated),
            Column.<StatusLine>of("Response received", StatusLine::received),
            Column.<StatusLine>of("Verified", StatusLine::verified),
            Column.<StatusLine>of("Effectiveness", StatusLine::effectiveness),
            Column.<StatusLine>of("Closure", StatusLine::closure));
        return excel.download("Audit status " + c.getCode(), columns, reports.statusForCycle(c));
    }
}
