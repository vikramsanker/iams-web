package com.iams.web.audit;

import com.iams.domain.*;
import com.iams.repo.*;
import com.iams.web.crud.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/audit-plans")
public class AuditPlanController extends CrudController<AuditPlan> {

    private final AuditCycleRepository cycles;
    private final AuditStandardRepository standards;
    private final DepartmentRepository departments;
    private final EmployeeRepository employees;
    private final AuditActualRepository actuals;

    public AuditPlanController(AuditPlanRepository plans, AuditCycleRepository cycles, AuditStandardRepository standards,
                               DepartmentRepository departments, EmployeeRepository employees, AuditActualRepository actuals) {
        super(plans, "Audit Plans", "Audit plan", "/audit-plans");
        this.cycles = cycles;
        this.standards = standards;
        this.departments = departments;
        this.employees = employees;
        this.actuals = actuals;
    }

    @Override protected AuditPlan newInstance() { return new AuditPlan(); }
    @Override protected Sort sort() { return Sort.by(Sort.Direction.DESC, "plannedDate"); }
    @Override protected List<RowAction> rowActions() { return List.of(new RowAction("Record result", "actual")); }

    @Override protected List<Column<AuditPlan>> columns() {
        return List.of(
            Column.<AuditPlan>of("Plan ID", AuditPlan::getId),
            Column.<AuditPlan>of("Audit cycle", p -> p.getCycle().getCode()),
            Column.<AuditPlan>of("Standard", p -> p.getStandard().getName()),
            Column.<AuditPlan>of("Department", p -> p.getDepartment().getName()),
            Column.<AuditPlan>of("Planned date", AuditPlan::getPlannedDate),
            Column.<AuditPlan>of("Auditor", p -> p.getAuditor().getFullName()),
            Column.<AuditPlan>of("Status", AuditPlan::getExecuteStatus),
            Column.<AuditPlan>of("Comments", AuditPlan::getComments));
    }

    @Override protected List<Field<AuditPlan>> fields() {
        return List.of(
            Field.<AuditPlan>select("cycle", "Audit cycle", AuditPlan::getCycle,
                    Option.of(cycles.findAll(Sort.by(Sort.Direction.DESC, "code")), AuditCycle::getCode)).required(),
            Field.<AuditPlan>select("standard", "Standard (criteria)", AuditPlan::getStandard,
                    Option.of(standards.findAll(Sort.by("name")), AuditStandard::getName)).required(),
            Field.<AuditPlan>select("department", "Department audited", AuditPlan::getDepartment,
                    Option.of(departments.findAll(Sort.by("name")), Department::getName)).required(),
            Field.<AuditPlan>select("auditor", "Auditor", AuditPlan::getAuditor,
                    Option.of(employees.findByStatusOrderByFirstName(EmployeeStatus.ACTIVE),
                            e -> e.getFullName() + (e.getDepartment() == null ? "" : " — " + e.getDepartment().getName())))
                    .required().help("Auditors can't audit their own department."),
            Field.<AuditPlan>date("plannedDate", "Planned date", AuditPlan::getPlannedDate).required(),
            Field.<AuditPlan>select("executeStatus", "Status", AuditPlan::getExecuteStatus, Option.of(ExecuteStatus.class)).required(),
            Field.<AuditPlan>textarea("comments", "Comments", AuditPlan::getComments));
    }

    @Override protected void validate(AuditPlan plan, BindingResult result) {
        Employee auditor = plan.getAuditor();
        if (auditor != null && plan.getDepartment() != null && auditor.getDepartment() != null
                && auditor.getDepartment().getId().equals(plan.getDepartment().getId())) {
            result.rejectValue("auditor", "independence", "An auditor can't audit their own department.");
        }
        if (auditor != null && auditor.getStatus() != EmployeeStatus.ACTIVE) {
            result.rejectValue("auditor", "inactive", "This employee is no longer active.");
        }
    }

    // ---- Recording what actually happened -------------------------------------------------

    public static class ActualForm {
        @NotNull @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) private LocalDate auditDate;
        @NotNull private Long auditorId;
        @NotNull private AuditStatus status;
        @Size(max = 1000) private String comments;

        public LocalDate getAuditDate() { return auditDate; }
        public void setAuditDate(LocalDate auditDate) { this.auditDate = auditDate; }
        public Long getAuditorId() { return auditorId; }
        public void setAuditorId(Long auditorId) { this.auditorId = auditorId; }
        public AuditStatus getStatus() { return status; }
        public void setStatus(AuditStatus status) { this.status = status; }
        public String getComments() { return comments; }
        public void setComments(String comments) { this.comments = comments; }
    }

    @GetMapping("/{id}/actual")
    public String actualForm(@ModelAttribute(name = "item", binding = false) AuditPlan plan, Model model) {
        ActualForm form = new ActualForm();
        actuals.findByPlan(plan).ifPresentOrElse(a -> {
            form.setAuditDate(a.getAuditDate());
            form.setAuditorId(a.getAuditor().getId());
            form.setStatus(a.getStatus());
            form.setComments(a.getComments());
        }, () -> {
            form.setAuditDate(plan.getPlannedDate());
            form.setAuditorId(plan.getAuditor().getId());
            form.setStatus(AuditStatus.IN_PROGRESS);
        });
        model.addAttribute("actual", form);
        return actualView(model);
    }

    private String actualView(Model model) {
        model.addAttribute("auditors", employees.findByStatusOrderByFirstName(EmployeeStatus.ACTIVE));
        model.addAttribute("statuses", AuditStatus.values());
        return "audit/actual";
    }

    @PostMapping("/{id}/actual")
    @Transactional
    public String saveActual(@ModelAttribute(name = "item", binding = false) AuditPlan plan, @Valid @ModelAttribute("actual") ActualForm form,
                             BindingResult result, Model model, RedirectAttributes redirect) {
        Employee auditor = form.getAuditorId() == null ? null : employees.findById(form.getAuditorId()).orElse(null);
        if (form.getAuditorId() != null && auditor == null) {
            result.rejectValue("auditorId", "missing", "Choose an auditor.");
        }
        if (result.hasErrors()) {
            return actualView(model);
        }
        AuditActual actual = actuals.findByPlan(plan).orElseGet(() -> {
            AuditActual a = new AuditActual();
            a.setPlan(plan);
            return a;
        });
        actual.setAuditDate(form.getAuditDate());
        actual.setAuditor(auditor);
        actual.setStatus(form.getStatus());
        actual.setComments(form.getComments());
        actuals.save(actual);
        if (form.getStatus() == AuditStatus.COMPLETED) {
            plan.setExecuteStatus(ExecuteStatus.COMPLETED);
        } else if (form.getStatus() == AuditStatus.CANCELLED) {
            plan.setExecuteStatus(ExecuteStatus.CANCELLED);
        }
        redirect.addFlashAttribute("message", "Audit result saved for plan " + plan.getId() + ".");
        return "redirect:/audit-plans";
    }
}
