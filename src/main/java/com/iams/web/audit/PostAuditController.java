package com.iams.web.audit;

import com.iams.domain.*;
import com.iams.repo.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Follow-up after an audit: report circulated, response received, corrective actions verified,
 * effectiveness and closure, per audit cycle and department.
 */
@Controller
@RequestMapping("/audit-plans/post-audit")
public class PostAuditController {

    private final AuditPlanRepository plans;
    private final AuditCycleRepository cycles;
    private final DepartmentRepository departments;
    private final PostAuditStatusRepository statuses;

    public PostAuditController(AuditPlanRepository plans, AuditCycleRepository cycles,
                               DepartmentRepository departments, PostAuditStatusRepository statuses) {
        this.plans = plans;
        this.cycles = cycles;
        this.departments = departments;
        this.statuses = statuses;
    }

    public record Row(AuditCycle cycle, Department department, PostAuditStatus status) {}

    @GetMapping
    public String list(Model model) {
        Map<String, Row> rows = new LinkedHashMap<>();
        for (AuditPlan p : plans.findByExecuteStatusInOrderByPlannedDate(
                List.of(ExecuteStatus.COMPLETED, ExecuteStatus.COMPLETED_BY_AUDITOR))) {
            String key = p.getCycle().getId() + "/" + p.getDepartment().getId();
            rows.computeIfAbsent(key, k -> new Row(p.getCycle(), p.getDepartment(),
                    statuses.findByCycleAndDepartment(p.getCycle(), p.getDepartment()).orElse(null)));
        }
        model.addAttribute("rows", new ArrayList<>(rows.values()));
        return "audit/post-audit-list";
    }

    public static class StatusForm {
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) private LocalDate circulatedDate;
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) private LocalDate receivedDate;
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) private LocalDate verifiedDate;
        @Size(max = 1000) private String effectiveness;
        @NotNull private CloseStatus closeStatus = CloseStatus.IN_PROGRESS;

        public LocalDate getCirculatedDate() { return circulatedDate; }
        public void setCirculatedDate(LocalDate d) { this.circulatedDate = d; }
        public LocalDate getReceivedDate() { return receivedDate; }
        public void setReceivedDate(LocalDate d) { this.receivedDate = d; }
        public LocalDate getVerifiedDate() { return verifiedDate; }
        public void setVerifiedDate(LocalDate d) { this.verifiedDate = d; }
        public String getEffectiveness() { return effectiveness; }
        public void setEffectiveness(String e) { this.effectiveness = e; }
        public CloseStatus getCloseStatus() { return closeStatus; }
        public void setCloseStatus(CloseStatus s) { this.closeStatus = s; }
    }

    @GetMapping("/{cycleId}/{departmentId}")
    public String form(@PathVariable Long cycleId, @PathVariable Long departmentId, Model model) {
        AuditCycle cycle = cycle(cycleId);
        Department department = department(departmentId);
        StatusForm form = new StatusForm();
        statuses.findByCycleAndDepartment(cycle, department).ifPresent(s -> {
            form.setCirculatedDate(s.getCirculatedDate());
            form.setReceivedDate(s.getReceivedDate());
            form.setVerifiedDate(s.getVerifiedDate());
            form.setEffectiveness(s.getEffectiveness());
            form.setCloseStatus(s.getCloseStatus());
        });
        model.addAttribute("status", form);
        return view(cycle, department, model);
    }

    private String view(AuditCycle cycle, Department department, Model model) {
        model.addAttribute("cycle", cycle);
        model.addAttribute("department", department);
        model.addAttribute("closeStatuses", CloseStatus.values());
        return "audit/post-audit-form";
    }

    @PostMapping("/{cycleId}/{departmentId}")
    public String save(@PathVariable Long cycleId, @PathVariable Long departmentId,
                       @Valid @ModelAttribute("status") StatusForm form, BindingResult result,
                       Model model, RedirectAttributes redirect) {
        AuditCycle cycle = cycle(cycleId);
        Department department = department(departmentId);
        if (!plans.findDepartmentsInCycle(cycle).contains(department)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        if (form.getReceivedDate() != null && form.getCirculatedDate() != null
                && form.getReceivedDate().isBefore(form.getCirculatedDate())) {
            result.rejectValue("receivedDate", "order", "Received date can't be before the circulated date.");
        }
        if (form.getCloseStatus() == CloseStatus.CLOSED && form.getVerifiedDate() == null) {
            result.rejectValue("verifiedDate", "required", "Enter the verification date before closing.");
        }
        if (result.hasErrors()) {
            return view(cycle, department, model);
        }
        PostAuditStatus s = statuses.findByCycleAndDepartment(cycle, department).orElseGet(() -> {
            PostAuditStatus n = new PostAuditStatus();
            n.setCycle(cycle);
            n.setDepartment(department);
            return n;
        });
        s.setCirculatedDate(form.getCirculatedDate());
        s.setReceivedDate(form.getReceivedDate());
        s.setVerifiedDate(form.getVerifiedDate());
        s.setEffectiveness(form.getEffectiveness());
        s.setCloseStatus(form.getCloseStatus());
        statuses.save(s);
        redirect.addFlashAttribute("message", "Post-audit status saved.");
        return "redirect:/audit-plans/post-audit";
    }

    private AuditCycle cycle(Long id) {
        return cycles.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    private Department department(Long id) {
        return departments.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }
}
