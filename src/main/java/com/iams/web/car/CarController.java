package com.iams.web.car;

import com.iams.domain.CarAttachment;
import com.iams.domain.CorrectiveAction;
import com.iams.domain.Employee;
import com.iams.domain.EmployeeStatus;
import com.iams.repo.AppUserRepository;
import com.iams.repo.CorrectiveActionRepository;
import com.iams.repo.EmployeeRepository;
import com.iams.security.CurrentUser;
import com.iams.service.CorrectiveActionService;
import com.iams.service.CorrectiveActionService.StepException;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Nonconformities for the people working on them: the auditee who responds and provides evidence,
 * and the auditor who reviews and verifies. Every step is checked again in {@link CorrectiveActionService}.
 */
@Controller
@RequestMapping("/car")
public class CarController {

    private final CorrectiveActionService service;
    private final CorrectiveActionRepository cars;
    private final EmployeeRepository employees;
    private final AppUserRepository users;
    private final CurrentUser currentUser;

    public CarController(CorrectiveActionService service, CorrectiveActionRepository cars, EmployeeRepository employees,
                         AppUserRepository users, CurrentUser currentUser) {
        this.service = service;
        this.cars = cars;
        this.employees = employees;
        this.users = users;
        this.currentUser = currentUser;
    }

    @GetMapping
    public String myActions(Model model) {
        Employee me = currentUser.employee().orElse(null);
        model.addAttribute("linked", me != null);
        if (me != null) {
            model.addAttribute("waiting", cars.findWaitingFor(me));
            model.addAttribute("involved", cars.findInvolving(me));
            model.addAttribute("myEmployeeId", me.getId());
        }
        return "car/my-actions";
    }

    @GetMapping("/{id}")
    public String detail(@PathVariable Long id, Model model) {
        return view(service.load(id), model, Map.of());
    }

    private String view(CorrectiveAction c, Model model, Map<String, String> errors) {
        model.addAttribute("car", c);
        model.addAttribute("isAuditee", service.isAuditee(c));
        model.addAttribute("isReviewer", service.isReviewer(c));
        model.addAttribute("isManager", service.isManager());
        model.addAttribute("auditeeHasAccount", users.existsByEmployee(c.getAuditee()));
        model.addAttribute("today", LocalDate.now());
        model.addAttribute("errors", errors);
        model.addAttribute("maxFiles", CorrectiveActionService.MAX_ATTACHMENTS);
        // The latest "returned"/"rejected" note, shown to the auditee while they rework.
        if (c.getStatus() == com.iams.domain.CarStatus.RAISED || c.getStatus() == com.iams.domain.CarStatus.ACTION_IN_PROGRESS) {
            List<com.iams.domain.CarEvent> events = c.getEvents();
            for (int i = events.size() - 1; i >= 0; i--) {
                com.iams.domain.CarEvent ev = events.get(i);
                if (ev.getToStatus() != null) {
                    if (ev.isSetback()) model.addAttribute("lastSetback", ev);
                    break;
                }
            }
        }
        if (service.isReviewer(c) && c.getStatus().isOpen()) {
            model.addAttribute("reassignTo", employees.findByStatusOrderByFirstName(EmployeeStatus.ACTIVE).stream()
                    .filter(e -> e.getDepartment() != null && e.getDepartment().getId().equals(c.getDepartment().getId()))
                    .toList());
        }
        return "car/detail";
    }

    // ---- Auditee ------------------------------------------------------------------------------

    @PostMapping("/{id}/response")
    public String response(@PathVariable Long id,
                           @RequestParam(defaultValue = "") String rootCause,
                           @RequestParam(defaultValue = "") String correction,
                           @RequestParam(defaultValue = "") String correctiveActionPlan,
                           @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate targetDate,
                           Model model, RedirectAttributes redirect) {
        Map<String, String> errors = new LinkedHashMap<>();
        if (rootCause.isBlank()) errors.put("rootCause", "Describe the root cause.");
        if (correction.isBlank()) errors.put("correction", "Describe the immediate correction.");
        if (correctiveActionPlan.isBlank()) errors.put("correctiveActionPlan", "Describe the corrective action.");
        tooLong(errors, "rootCause", rootCause);
        tooLong(errors, "correction", correction);
        tooLong(errors, "correctiveActionPlan", correctiveActionPlan);
        if (targetDate == null) errors.put("targetDate", "Give a target completion date.");
        else if (targetDate.isBefore(LocalDate.now())) errors.put("targetDate", "The target date can't be in the past.");
        else if (targetDate.isAfter(LocalDate.now().plusYears(1))) errors.put("targetDate", "The target date must be within a year.");
        if (!errors.isEmpty()) {
            CorrectiveAction c = service.load(id);
            model.addAttribute("draft", Map.of("rootCause", rootCause, "correction", correction,
                    "correctiveActionPlan", correctiveActionPlan, "targetDate", targetDate == null ? "" : targetDate.toString()));
            return view(c, model, errors);
        }
        return step(id, redirect, "Response submitted to the auditor for review.",
                () -> service.submitResponse(id, rootCause, correction, correctiveActionPlan, targetDate));
    }

    @PostMapping("/{id}/files")
    public String upload(@PathVariable Long id, @RequestParam(name = "files", required = false) List<MultipartFile> files,
                         RedirectAttributes redirect) {
        List<MultipartFile> real = files == null ? List.of() : files.stream().filter(f -> !f.isEmpty()).toList();
        if (real.isEmpty()) {
            redirect.addFlashAttribute("error", "Choose one or more files to upload.");
            return "redirect:/car/" + id;
        }
        return step(id, redirect, real.size() == 1 ? "File uploaded." : real.size() + " files uploaded.",
                () -> real.forEach(f -> service.addFile(id, f)));
    }

    @PostMapping("/{id}/files/{fileId}/delete")
    public String removeFile(@PathVariable Long id, @PathVariable Long fileId, RedirectAttributes redirect) {
        return step(id, redirect, "File removed.", () -> service.removeFile(id, fileId));
    }

    @PostMapping("/{id}/evidence")
    public String evidence(@PathVariable Long id, @RequestParam(defaultValue = "") String summary, RedirectAttributes redirect) {
        if (summary.isBlank()) {
            redirect.addFlashAttribute("error", "Summarise what was done and what the files show.");
            return "redirect:/car/" + id;
        }
        if (summary.length() > 4000) {
            redirect.addFlashAttribute("error", "Keep the summary under 4,000 characters.");
            return "redirect:/car/" + id;
        }
        return step(id, redirect, "Closure evidence submitted to the auditor for verification.",
                () -> service.submitEvidence(id, summary));
    }

    // ---- Auditor ------------------------------------------------------------------------------

    @PostMapping("/{id}/review")
    public String review(@PathVariable Long id, @RequestParam String decision,
                         @RequestParam(defaultValue = "") String comment, RedirectAttributes redirect) {
        boolean accept = "accept".equals(decision);
        return step(id, redirect, accept ? "Response accepted. The auditee can now carry out the actions and upload evidence."
                        : "Response returned to the auditee for rework.",
                () -> service.reviewResponse(id, accept, comment));
    }

    @PostMapping("/{id}/verify")
    public String verify(@PathVariable Long id, @RequestParam String decision,
                         @RequestParam(defaultValue = "") String comment,
                         @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate newTargetDate,
                         RedirectAttributes redirect) {
        boolean close = "close".equals(decision);
        return step(id, redirect, close ? "NC verified and closed." : "Evidence rejected; the NC is back with the auditee.",
                () -> service.verify(id, close, comment, newTargetDate));
    }

    @PostMapping("/{id}/reassign")
    public String reassign(@PathVariable Long id, @RequestParam(required = false) Long auditeeId,
                           @RequestParam(defaultValue = "") String comment, RedirectAttributes redirect) {
        if (auditeeId == null) {
            redirect.addFlashAttribute("error", "Choose who to reassign the NC to.");
            return "redirect:/car/" + id;
        }
        return step(id, redirect, "NC reassigned.", () -> service.reassign(id, auditeeId, comment));
    }

    @PostMapping("/{id}/cancel")
    public String cancel(@PathVariable Long id, @RequestParam(defaultValue = "") String reason, RedirectAttributes redirect) {
        return step(id, redirect, "NC cancelled.", () -> service.cancel(id, reason));
    }

    // ---- Files --------------------------------------------------------------------------------

    @GetMapping("/{id}/files/{fileId}")
    public ResponseEntity<byte[]> download(@PathVariable Long id, @PathVariable Long fileId) {
        CarAttachment a = service.file(id, fileId);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(a.getContentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename(a.getFileName(), java.nio.charset.StandardCharsets.UTF_8).build().toString())
                .body(a.getContent().getData());
    }

    // ---- helpers ------------------------------------------------------------------------------

    private String step(Long id, RedirectAttributes redirect, String success, Runnable action) {
        try {
            action.run();
            redirect.addFlashAttribute("message", success);
        } catch (StepException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/car/" + id;
    }

    private static void tooLong(Map<String, String> errors, String field, String value) {
        if (value.length() > 4000) errors.putIfAbsent(field, "Keep this under 4,000 characters.");
    }
}
