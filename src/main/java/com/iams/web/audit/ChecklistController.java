package com.iams.web.audit;

import com.iams.domain.*;
import com.iams.repo.*;
import com.iams.security.CurrentUser;
import com.iams.service.CorrectiveActionService;
import com.iams.service.ExcelExportService;
import com.iams.web.crud.Column;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * The auditor's working screen: pick one of your open audits, go through the department's
 * requirements and record a finding for each one, then mark the audit complete.
 */
@Controller
@RequestMapping("/checklist")
public class ChecklistController {

    private final CurrentUser currentUser;
    private final AuditPlanRepository plans;
    private final AuditCycleRepository cycles;
    private final DepartmentRepository departments;
    private final RequirementRepository requirements;
    private final ChecklistEntryRepository entries;
    private final FindingCategoryRepository findingCategories;
    private final EmployeeRepository employees;
    private final ExcelExportService excel;
    private final CorrectiveActionService carService;
    private final CorrectiveActionRepository cars;

    public ChecklistController(CurrentUser currentUser, AuditPlanRepository plans, AuditCycleRepository cycles,
                               DepartmentRepository departments, RequirementRepository requirements,
                               ChecklistEntryRepository entries, FindingCategoryRepository findingCategories,
                               EmployeeRepository employees, ExcelExportService excel,
                               CorrectiveActionService carService, CorrectiveActionRepository cars) {
        this.currentUser = currentUser;
        this.plans = plans;
        this.cycles = cycles;
        this.departments = departments;
        this.requirements = requirements;
        this.entries = entries;
        this.findingCategories = findingCategories;
        this.employees = employees;
        this.excel = excel;
        this.carService = carService;
        this.cars = cars;
    }

    @GetMapping
    public String index(@RequestParam(required = false) Long cycle, @RequestParam(required = false) Long department, Model model) {
        Employee me = currentUser.employee().orElse(null);
        if (me == null) {
            model.addAttribute("notLinked", true);
            return "audit/checklist";
        }
        model.addAttribute("cycles", plans.findOpenCyclesForAuditor(me));
        if (cycle != null) {
            AuditCycle c = cycles.findById(cycle).orElse(null);
            model.addAttribute("cycle", c);
            if (c != null) {
                List<Department> myDepartments = plans.findOpenDepartmentsForAuditor(me, c);
                model.addAttribute("departments", myDepartments);
                Department d = department == null ? null : departments.findById(department).orElse(null);
                if (d != null && myDepartments.contains(d)) {
                    model.addAttribute("department", d);
                    model.addAttribute("openRequirements", requirements.findOpenForCycle(d, c));
                    model.addAttribute("entries", entries.findByCycleAndDepartmentOrderByRecordedAt(c, d));
                    java.util.Map<Long, CorrectiveAction> carByEntry = new java.util.HashMap<>();
                    cars.findByCycleAndDepartment(c, d).forEach(a -> carByEntry.put(a.getEntry().getId(), a));
                    model.addAttribute("carByEntry", carByEntry);
                }
            }
        }
        return "audit/checklist";
    }

    public static class EntryForm {
        @NotNull @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) private LocalDate auditStart;
        @NotNull @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) private LocalDate auditEnd;
        @NotNull(message = "Choose the auditee.") private Long auditeeId;
        @NotNull(message = "Choose a finding category.") private Long findingCategoryId;
        @Size(max = 4000) private String objectiveEvidence;
        @Size(max = 4000) private String comments;

        public LocalDate getAuditStart() { return auditStart; }
        public void setAuditStart(LocalDate v) { this.auditStart = v; }
        public LocalDate getAuditEnd() { return auditEnd; }
        public void setAuditEnd(LocalDate v) { this.auditEnd = v; }
        public Long getAuditeeId() { return auditeeId; }
        public void setAuditeeId(Long v) { this.auditeeId = v; }
        public Long getFindingCategoryId() { return findingCategoryId; }
        public void setFindingCategoryId(Long v) { this.findingCategoryId = v; }
        public String getObjectiveEvidence() { return objectiveEvidence; }
        public void setObjectiveEvidence(String v) { this.objectiveEvidence = v; }
        public String getComments() { return comments; }
        public void setComments(String v) { this.comments = v; }
    }

    // ---- Record a new finding -------------------------------------------------------------

    @GetMapping("/record/{requirementId}")
    public String recordForm(@PathVariable Long requirementId, @RequestParam Long cycle, Model model) {
        Requirement r = requirement(requirementId);
        AuditCycle c = cycle(cycle);
        requireOpenAudit(c, r.getDepartment());
        EntryForm form = new EntryForm();
        form.setAuditStart(LocalDate.now());
        form.setAuditEnd(LocalDate.now());
        model.addAttribute("entry", form);
        return entryView(r, c, null, model);
    }

    @PostMapping("/record/{requirementId}")
    @Transactional
    public String record(@PathVariable Long requirementId, @RequestParam Long cycle,
                         @Valid @ModelAttribute("entry") EntryForm form, BindingResult result,
                         Model model, RedirectAttributes redirect) {
        Requirement r = requirement(requirementId);
        AuditCycle c = cycle(cycle);
        Employee me = requireOpenAudit(c, r.getDepartment());
        if (entries.existsByRequirementAndCycle(r, c)) {
            redirect.addFlashAttribute("error", "This requirement already has a finding for " + c.getCode() + ".");
            return backTo(c, r.getDepartment());
        }
        ChecklistEntry e = new ChecklistEntry();
        e.setRequirement(r);
        e.setCycle(c);
        e.setDepartment(r.getDepartment());
        e.setAuditor(me);
        e.setRecordedAt(Instant.now());
        if (!apply(form, e, result)) {
            return entryView(r, c, null, model);
        }
        entries.save(e);
        carService.syncDraft(e);
        redirect.addFlashAttribute("message", e.getFindingCategory().getFindingType() == FindingType.NON_COMPLIANCE
                ? "Finding recorded. A draft NC has been raised; it goes to the auditee when you mark the audit complete."
                : "Finding recorded.");
        return backTo(c, r.getDepartment());
    }

    // ---- Edit an existing finding ---------------------------------------------------------

    @GetMapping("/entries/{id}")
    public String editForm(@PathVariable Long id, Model model) {
        ChecklistEntry e = editableEntry(id);
        EntryForm form = new EntryForm();
        form.setAuditStart(e.getAuditStart());
        form.setAuditEnd(e.getAuditEnd());
        form.setAuditeeId(e.getAuditee().getId());
        form.setFindingCategoryId(e.getFindingCategory().getId());
        form.setObjectiveEvidence(e.getObjectiveEvidence());
        form.setComments(e.getComments());
        model.addAttribute("entry", form);
        return entryView(e.getRequirement(), e.getCycle(), e, model);
    }

    @PostMapping("/entries/{id}")
    @Transactional
    public String edit(@PathVariable Long id, @Valid @ModelAttribute("entry") EntryForm form, BindingResult result,
                       Model model, RedirectAttributes redirect) {
        ChecklistEntry e = editableEntry(id);
        if (!apply(form, e, result)) {
            return entryView(e.getRequirement(), e.getCycle(), e, model);
        }
        carService.syncDraft(e);
        redirect.addFlashAttribute("message", "Finding updated.");
        return backTo(e.getCycle(), e.getDepartment());
    }

    // ---- Finish the audit -----------------------------------------------------------------

    @PostMapping("/complete")
    @Transactional
    public String complete(@RequestParam Long cycle, @RequestParam Long department, RedirectAttributes redirect) {
        AuditCycle c = cycle(cycle);
        Department d = departments.findById(department).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        Employee me = requireOpenAudit(c, d);
        List<AuditPlan> open = plans.findByCycleAndDepartmentAndAuditorAndExecuteStatus(c, d, me, ExecuteStatus.PLANNED);
        open.forEach(p -> p.setExecuteStatus(ExecuteStatus.COMPLETED_BY_AUDITOR));
        int issued = carService.issueDrafts(c, d, me);
        redirect.addFlashAttribute("message", "Audit of " + d.getName() + " for " + c.getCode() + " marked complete. "
                + (issued == 0 ? "No nonconformities were raised." : issued + " nonconformit" + (issued == 1 ? "y has" : "ies have")
                   + " been issued to the auditees for root cause and corrective action."));
        return "redirect:/checklist?cycle=" + c.getId();
    }

    @GetMapping("/export")
    public ResponseEntity<byte[]> export(@RequestParam Long cycle, @RequestParam Long department) {
        AuditCycle c = cycle(cycle);
        Department d = departments.findById(department).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        Employee me = currentUser.employee().orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN));
        if (!plans.existsByCycleAndDepartmentAndAuditor(c, d, me)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        return excel.download("Checklist " + c.getCode() + " " + d.getName(), exportColumns(),
                entries.findByCycleAndDepartmentOrderByRecordedAt(c, d));
    }

    static List<Column<ChecklistEntry>> exportColumns() {
        return List.of(
            Column.<ChecklistEntry>of("Audit cycle", e -> e.getCycle().getCode()),
            Column.<ChecklistEntry>of("Department", e -> e.getDepartment().getName()),
            Column.<ChecklistEntry>of("Standard", e -> e.getRequirement().getClause().getStandard().getName()),
            Column.<ChecklistEntry>of("Clause", e -> e.getRequirement().getClause().getClauseNo()),
            Column.<ChecklistEntry>of("Subheader", e -> e.getRequirement().getSubheader()),
            Column.<ChecklistEntry>of("Requirement", e -> e.getRequirement().getRequirementText()),
            Column.<ChecklistEntry>of("Finding", e -> e.getFindingCategory().getDescription()),
            Column.<ChecklistEntry>of("Type", e -> e.getFindingCategory().getFindingType()),
            Column.<ChecklistEntry>of("Objective evidence", ChecklistEntry::getObjectiveEvidence),
            Column.<ChecklistEntry>of("Comments", ChecklistEntry::getComments),
            Column.<ChecklistEntry>of("Audit start", ChecklistEntry::getAuditStart),
            Column.<ChecklistEntry>of("Audit end", ChecklistEntry::getAuditEnd),
            Column.<ChecklistEntry>of("Auditor", e -> e.getAuditor().getFullName()),
            Column.<ChecklistEntry>of("Auditee", e -> e.getAuditee().getFullName()));
    }

    // ---- helpers --------------------------------------------------------------------------

    private boolean apply(EntryForm form, ChecklistEntry e, BindingResult result) {
        if (form.getAuditStart() != null && form.getAuditEnd() != null && form.getAuditEnd().isBefore(form.getAuditStart())) {
            result.rejectValue("auditEnd", "order", "End date can't be before the start date.");
        }
        Employee auditee = form.getAuditeeId() == null ? null : employees.findById(form.getAuditeeId()).orElse(null);
        FindingCategory fc = form.getFindingCategoryId() == null ? null : findingCategories.findById(form.getFindingCategoryId()).orElse(null);
        if (form.getAuditeeId() != null && auditee == null) result.rejectValue("auditeeId", "missing", "Choose the auditee.");
        if (form.getFindingCategoryId() != null && fc == null) result.rejectValue("findingCategoryId", "missing", "Choose a finding category.");
        if (result.hasErrors()) return false;
        e.setAuditStart(form.getAuditStart());
        e.setAuditEnd(form.getAuditEnd());
        e.setAuditee(auditee);
        e.setFindingCategory(fc);
        e.setObjectiveEvidence(form.getObjectiveEvidence());
        e.setComments(form.getComments());
        return true;
    }

    private String entryView(Requirement r, AuditCycle c, ChecklistEntry existing, Model model) {
        model.addAttribute("requirement", r);
        model.addAttribute("cycle", c);
        model.addAttribute("existing", existing);
        model.addAttribute("auditees", employees.findByStatusOrderByFirstName(EmployeeStatus.ACTIVE).stream()
                .filter(e -> e.getDepartment() != null && e.getDepartment().getId().equals(r.getDepartment().getId()))
                .toList());
        model.addAttribute("findingCategories", findingCategories.findAll(Sort.by("code")));
        return "audit/checklist-entry";
    }

    /** The signed-in user must be the planned auditor of an audit that is still open. */
    private Employee requireOpenAudit(AuditCycle c, Department d) {
        Employee me = currentUser.employee().orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN));
        if (plans.findByCycleAndDepartmentAndAuditorAndExecuteStatus(c, d, me, ExecuteStatus.PLANNED).isEmpty()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You have no open audit of this department in this cycle.");
        }
        return me;
    }

    private ChecklistEntry editableEntry(Long id) {
        ChecklistEntry e = entries.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        Employee me = requireOpenAudit(e.getCycle(), e.getDepartment());
        if (!e.getAuditor().getId().equals(me.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the auditor who recorded this finding can change it.");
        }
        return e;
    }

    private Requirement requirement(Long id) {
        return requirements.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    private AuditCycle cycle(Long id) {
        return cycles.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    private String backTo(AuditCycle c, Department d) {
        return "redirect:/checklist?cycle=" + c.getId() + "&department=" + d.getId();
    }
}
