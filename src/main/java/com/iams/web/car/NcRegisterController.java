package com.iams.web.car;

import com.iams.domain.CarStatus;
import com.iams.domain.CorrectiveAction;
import com.iams.repo.CorrectiveActionRepository;
import com.iams.service.ExcelExportService;
import com.iams.web.crud.Column;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

/** Every issued nonconformity across all departments, for audit managers. */
@Controller
@RequestMapping("/corrective-actions")
public class NcRegisterController {

    private final CorrectiveActionRepository cars;
    private final ExcelExportService excel;

    public NcRegisterController(CorrectiveActionRepository cars, ExcelExportService excel) {
        this.cars = cars;
        this.excel = excel;
    }

    private List<CorrectiveAction> select(String view) {
        Set<CarStatus> statuses = switch (view) {
            case "closed" -> EnumSet.of(CarStatus.CLOSED);
            case "all" -> EnumSet.of(CarStatus.RAISED, CarStatus.RESPONSE_SUBMITTED, CarStatus.ACTION_IN_PROGRESS,
                    CarStatus.EVIDENCE_SUBMITTED, CarStatus.CLOSED, CarStatus.CANCELLED);
            case "draft" -> EnumSet.of(CarStatus.DRAFT);
            default -> EnumSet.of(CarStatus.RAISED, CarStatus.RESPONSE_SUBMITTED, CarStatus.ACTION_IN_PROGRESS,
                    CarStatus.EVIDENCE_SUBMITTED);
        };
        List<CorrectiveAction> rows = cars.findByStatusInOrderByCarNoDesc(statuses);
        if ("overdue".equals(view)) {
            rows = rows.stream().filter(CorrectiveAction::isOverdue).toList();
        }
        return rows;
    }

    @GetMapping
    public String list(@RequestParam(defaultValue = "open") String view, Model model) {
        model.addAttribute("view", view);
        model.addAttribute("rows", select(view));
        return "car/register";
    }

    @GetMapping("/export")
    public ResponseEntity<byte[]> export(@RequestParam(defaultValue = "all") String view) {
        List<Column<CorrectiveAction>> columns = List.of(
            Column.<CorrectiveAction>of("NC no.", CorrectiveAction::getCarNo),
            Column.<CorrectiveAction>of("Audit cycle", c -> c.getCycle().getCode()),
            Column.<CorrectiveAction>of("Department", c -> c.getDepartment().getName()),
            Column.<CorrectiveAction>of("Standard", c -> c.getEntry().getRequirement().getClause().getStandard().getName()),
            Column.<CorrectiveAction>of("Clause", c -> c.getEntry().getRequirement().getClause().getClauseNo()),
            Column.<CorrectiveAction>of("Grade", c -> c.getFindingCategory().getDescription()),
            Column.<CorrectiveAction>of("Statement", CorrectiveAction::getStatement),
            Column.<CorrectiveAction>of("Auditor", c -> c.getAuditor().getFullName()),
            Column.<CorrectiveAction>of("Auditee", c -> c.getAuditee().getFullName()),
            Column.<CorrectiveAction>of("Status", CorrectiveAction::getStatus),
            Column.<CorrectiveAction>of("Overdue", CorrectiveAction::isOverdue),
            Column.<CorrectiveAction>of("Raised", CorrectiveAction::getRaisedDate),
            Column.<CorrectiveAction>of("Response due", CorrectiveAction::getResponseDue),
            Column.<CorrectiveAction>of("Root cause", CorrectiveAction::getRootCause),
            Column.<CorrectiveAction>of("Correction", CorrectiveAction::getCorrection),
            Column.<CorrectiveAction>of("Corrective action", CorrectiveAction::getCorrectiveActionPlan),
            Column.<CorrectiveAction>of("Target date", CorrectiveAction::getTargetDate),
            Column.<CorrectiveAction>of("Evidence summary", CorrectiveAction::getEvidenceSummary),
            Column.<CorrectiveAction>of("Closed", CorrectiveAction::getClosedDate));
        return excel.download("NC register", columns, select(view));
    }
}
