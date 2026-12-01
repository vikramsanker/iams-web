package com.iams.service;

import com.iams.domain.*;
import com.iams.repo.CarAttachmentRepository;
import com.iams.repo.CorrectiveActionRepository;
import com.iams.repo.EmployeeRepository;
import com.iams.security.CurrentUser;
import com.iams.security.IamsPrincipal;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

/**
 * The nonconformity life cycle, and who may take each step:
 *
 * <pre>
 *  DRAFT ──(auditor marks audit complete)──▶ RAISED ──(auditee: root cause, correction,
 *  corrective action, target date)──▶ RESPONSE_SUBMITTED ──(auditor accepts)──▶ ACTION_IN_PROGRESS
 *  ──(auditee uploads evidence and submits)──▶ EVIDENCE_SUBMITTED ──(auditor verifies)──▶ CLOSED
 *
 *  RESPONSE_SUBMITTED ──(auditor returns)──▶ RAISED
 *  EVIDENCE_SUBMITTED ──(auditor rejects)──▶ ACTION_IN_PROGRESS
 *  any open state ──(NC register manager cancels)──▶ CANCELLED
 * </pre>
 *
 * The auditor of the finding reviews and verifies; holders of the NC Register permission can also do so,
 * reassign the auditee or cancel.
 */
@Service
@Transactional
public class CorrectiveActionService {

    public static final int MAX_ATTACHMENTS = 20;
    public static final long MAX_FILE_BYTES = 10L * 1024 * 1024;

    /** Allowed evidence file types, by extension. The stored content type comes from here, not the browser. */
    static final Map<String, String> ALLOWED_TYPES = Map.ofEntries(
            Map.entry("pdf", "application/pdf"),
            Map.entry("png", "image/png"),
            Map.entry("jpg", "image/jpeg"),
            Map.entry("jpeg", "image/jpeg"),
            Map.entry("gif", "image/gif"),
            Map.entry("txt", "text/plain"),
            Map.entry("csv", "text/csv"),
            Map.entry("doc", "application/msword"),
            Map.entry("docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document"),
            Map.entry("xls", "application/vnd.ms-excel"),
            Map.entry("xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"),
            Map.entry("ppt", "application/vnd.ms-powerpoint"),
            Map.entry("pptx", "application/vnd.openxmlformats-officedocument.presentationml.presentation"),
            Map.entry("msg", "application/vnd.ms-outlook"),
            Map.entry("eml", "message/rfc822"),
            Map.entry("zip", "application/zip"));

    private final CorrectiveActionRepository actions;
    private final CarAttachmentRepository attachments;
    private final EmployeeRepository employees;
    private final CurrentUser currentUser;

    public CorrectiveActionService(CorrectiveActionRepository actions, CarAttachmentRepository attachments,
                                   EmployeeRepository employees, CurrentUser currentUser) {
        this.actions = actions;
        this.attachments = attachments;
        this.employees = employees;
        this.currentUser = currentUser;
    }

    /** A step that isn't allowed right now, with a message for the user. */
    public static class StepException extends RuntimeException {
        public StepException(String message) { super(message); }
    }

    // ---- Who is looking ---------------------------------------------------------------------

    public boolean isManager() {
        return currentUser.principal().map(p -> p.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals(Permission.CORRECTIVE_ACTIONS.getAuthority()))).orElse(false);
    }

    private Long myEmployeeId() {
        return currentUser.principal().map(IamsPrincipal::getEmployeeId).orElse(null);
    }

    public boolean isAuditee(CorrectiveAction c) {
        Long me = myEmployeeId();
        return me != null && me.equals(c.getAuditee().getId());
    }

    public boolean isAuditor(CorrectiveAction c) {
        Long me = myEmployeeId();
        return me != null && me.equals(c.getAuditor().getId());
    }

    /** The finding's auditor, or an NC register manager. */
    public boolean isReviewer(CorrectiveAction c) {
        return isAuditor(c) || isManager();
    }

    public boolean canView(CorrectiveAction c) {
        if (c.getStatus() == CarStatus.DRAFT) return isAuditor(c) || isManager();
        return isAuditee(c) || isAuditor(c) || isManager();
    }

    @Transactional(readOnly = true)
    public CorrectiveAction load(Long id) {
        CorrectiveAction c = actions.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (!canView(c)) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        return c;
    }

    // ---- From the audit checklist ---------------------------------------------------------

    /** Keeps a draft NC in step with a checklist finding while the audit is still open. */
    public void syncDraft(ChecklistEntry entry) {
        CorrectiveAction existing = actions.findByEntry(entry).orElse(null);
        boolean nonCompliant = entry.getFindingCategory().getFindingType() == FindingType.NON_COMPLIANCE;
        if (existing != null && existing.getStatus() != CarStatus.DRAFT) {
            return; // already issued; the finding is frozen by then anyway
        }
        if (!nonCompliant) {
            if (existing != null) actions.delete(existing);
            return;
        }
        CorrectiveAction c = existing;
        if (c == null) {
            c = new CorrectiveAction();
            c.setEntry(entry);
            c.setCycle(entry.getCycle());
            c.setDepartment(entry.getDepartment());
            c.setAuditor(entry.getAuditor());
            c.setCreatedAt(Instant.now());
            c.setCarNo(nextNumber());
            event(c, CarEvent.CREATED, CarStatus.DRAFT, null);
        }
        c.setFindingCategory(entry.getFindingCategory());
        c.setAuditee(entry.getAuditee());
        c.setStatement(statement(entry));
        c.setUpdatedAt(Instant.now());
        actions.save(c);
    }

    /** Issues the auditor's draft NCs for an audit when they mark it complete. Returns how many. */
    public int issueDrafts(AuditCycle cycle, Department department, Employee auditor) {
        List<CorrectiveAction> drafts = actions.findByCycleAndDepartmentAndAuditorAndStatus(
                cycle, department, auditor, CarStatus.DRAFT);
        LocalDate today = LocalDate.now();
        for (CorrectiveAction c : drafts) {
            c.setRaisedDate(today);
            c.setResponseDue(today.plusDays(c.getFindingCategory().responseDaysOrDefault()));
            move(c, CarStatus.RAISED, CarEvent.RAISED, "Response due " + c.getResponseDue() + ".");
        }
        return drafts.size();
    }

    static String statement(ChecklistEntry e) {
        Requirement r = e.getRequirement();
        StringBuilder sb = new StringBuilder();
        sb.append("Requirement (").append(r.getClause().getStandard().getName()).append(" clause ")
          .append(r.getClause().getClauseNo()).append("): ").append(r.getRequirementText());
        if (e.getObjectiveEvidence() != null && !e.getObjectiveEvidence().isBlank()) {
            sb.append("\n\nFinding: ").append(e.getObjectiveEvidence().trim());
        }
        if (e.getComments() != null && !e.getComments().isBlank()) {
            sb.append("\n\nAuditor's comments: ").append(e.getComments().trim());
        }
        String s = sb.toString();
        return s.length() > 4000 ? s.substring(0, 3997) + "..." : s;
    }

    private String nextNumber() {
        String prefix = "NC-" + LocalDate.now().getYear() + "-";
        String max = actions.findMaxNumber(prefix);
        int n = max == null ? 1 : Integer.parseInt(max.substring(prefix.length())) + 1;
        return prefix + String.format("%04d", n);
    }

    // ---- Auditee steps --------------------------------------------------------------------

    public void submitResponse(Long id, String rootCause, String correction, String plan, LocalDate targetDate) {
        CorrectiveAction c = load(id);
        requireAuditee(c);
        requireStatus(c, CarStatus.RAISED);
        c.setRootCause(rootCause.trim());
        c.setCorrection(correction.trim());
        c.setCorrectiveActionPlan(plan.trim());
        c.setTargetDate(targetDate);
        move(c, CarStatus.RESPONSE_SUBMITTED, CarEvent.RESPONSE_SUBMITTED, "Target completion " + targetDate + ".");
    }

    public void addFile(Long id, MultipartFile file) {
        CorrectiveAction c = load(id);
        requireAuditee(c);
        requireStatus(c, CarStatus.ACTION_IN_PROGRESS);
        if (file == null || file.isEmpty()) throw new StepException("Choose a file to upload.");
        if (file.getSize() > MAX_FILE_BYTES) throw new StepException("Files must be 10 MB or smaller.");
        if (c.getAttachments().size() >= MAX_ATTACHMENTS) {
            throw new StepException("An NC can have at most " + MAX_ATTACHMENTS + " files.");
        }
        String name = cleanFileName(file.getOriginalFilename());
        String type = ALLOWED_TYPES.get(extension(name));
        if (type == null) {
            throw new StepException("That file type isn't accepted. Use PDF, images, Office documents, text, email or ZIP files.");
        }
        FileContent content = new FileContent();
        try {
            content.setData(file.getBytes());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        CarAttachment a = new CarAttachment();
        a.setAction(c);
        a.setFileName(name);
        a.setContentType(type);
        a.setSizeBytes(file.getSize());
        a.setUploadedBy(actorName());
        a.setUploadedAt(Instant.now());
        a.setContent(content);
        c.getAttachments().add(a);
        event(c, CarEvent.FILE_ADDED, null, name);
        c.setUpdatedAt(Instant.now());
    }

    public void removeFile(Long id, Long fileId) {
        CorrectiveAction c = load(id);
        requireAuditee(c);
        requireStatus(c, CarStatus.ACTION_IN_PROGRESS);
        CarAttachment a = attachment(c, fileId);
        if (a.isSubmitted()) throw new StepException("Files already submitted for verification can't be removed.");
        c.getAttachments().remove(a);
        event(c, CarEvent.FILE_REMOVED, null, a.getFileName());
        c.setUpdatedAt(Instant.now());
    }

    public void submitEvidence(Long id, String summary) {
        CorrectiveAction c = load(id);
        requireAuditee(c);
        requireStatus(c, CarStatus.ACTION_IN_PROGRESS);
        if (c.getAttachments().isEmpty()) throw new StepException("Upload at least one evidence file first.");
        c.getAttachments().forEach(a -> a.setSubmitted(true));
        c.setEvidenceSummary(summary.trim());
        move(c, CarStatus.EVIDENCE_SUBMITTED, CarEvent.EVIDENCE_SUBMITTED, summary.trim());
    }

    // ---- Auditor steps --------------------------------------------------------------------

    public void reviewResponse(Long id, boolean accept, String comment) {
        CorrectiveAction c = load(id);
        requireReviewer(c);
        requireStatus(c, CarStatus.RESPONSE_SUBMITTED);
        if (accept) {
            move(c, CarStatus.ACTION_IN_PROGRESS, CarEvent.RESPONSE_ACCEPTED, blankToNull(comment));
        } else {
            requireComment(comment, "Say what needs to change in the response.");
            LocalDate minimumDue = LocalDate.now().plusDays(7);
            if (c.getResponseDue() == null || c.getResponseDue().isBefore(minimumDue)) {
                c.setResponseDue(minimumDue);
            }
            move(c, CarStatus.RAISED, CarEvent.RESPONSE_RETURNED, comment.trim());
        }
    }

    public void verify(Long id, boolean close, String comment, LocalDate newTargetDate) {
        CorrectiveAction c = load(id);
        requireReviewer(c);
        requireStatus(c, CarStatus.EVIDENCE_SUBMITTED);
        if (close) {
            c.setClosedDate(LocalDate.now());
            move(c, CarStatus.CLOSED, CarEvent.CLOSED, blankToNull(comment));
        } else {
            requireComment(comment, "Say why the evidence isn't sufficient.");
            if (newTargetDate != null) {
                if (newTargetDate.isBefore(LocalDate.now())) throw new StepException("The new target date can't be in the past.");
                c.setTargetDate(newTargetDate);
            }
            move(c, CarStatus.ACTION_IN_PROGRESS, CarEvent.EVIDENCE_REJECTED, comment.trim());
        }
    }

    public void reassign(Long id, Long employeeId, String comment) {
        CorrectiveAction c = load(id);
        requireReviewer(c);
        if (!c.getStatus().isOpen()) throw new StepException("Only open NCs can be reassigned.");
        Employee e = employees.findById(employeeId).orElseThrow(() -> new StepException("Choose an employee."));
        if (e.getStatus() != EmployeeStatus.ACTIVE) throw new StepException("That employee is no longer active.");
        if (e.getId().equals(c.getAuditee().getId())) throw new StepException("The NC is already assigned to " + e.getFullName() + ".");
        String from = c.getAuditee().getFullName();
        c.setAuditee(e);
        event(c, CarEvent.REASSIGNED, null, "From " + from + " to " + e.getFullName()
                + (comment == null || comment.isBlank() ? "." : ": " + comment.trim()));
        c.setUpdatedAt(Instant.now());
    }

    public void cancel(Long id, String reason) {
        CorrectiveAction c = load(id);
        if (!isManager()) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        if (!c.getStatus().isOpen()) throw new StepException("Only open NCs can be cancelled.");
        requireComment(reason, "Give a reason for cancelling.");
        move(c, CarStatus.CANCELLED, CarEvent.CANCELLED, reason.trim());
    }

    @Transactional(readOnly = true)
    public CarAttachment file(Long id, Long fileId) {
        CorrectiveAction c = load(id);
        CarAttachment a = attachment(c, fileId);
        a.getContent().getData(); // load the bytes inside the transaction
        return a;
    }

    // ---- helpers --------------------------------------------------------------------------

    private void move(CorrectiveAction c, CarStatus to, String type, String comment) {
        c.setStatus(to);
        c.setUpdatedAt(Instant.now());
        event(c, type, to, comment);
        actions.save(c);
    }

    private void event(CorrectiveAction c, String type, CarStatus to, String comment) {
        CarEvent e = new CarEvent();
        e.setAction(c);
        e.setAt(Instant.now());
        e.setActor(actorName());
        e.setType(type);
        e.setToStatus(to);
        e.setComment(comment == null ? null : comment.length() > 2000 ? comment.substring(0, 2000) : comment);
        c.getEvents().add(e);
    }

    private String actorName() {
        return currentUser.principal().map(IamsPrincipal::getDisplayName).orElse("System");
    }

    private void requireAuditee(CorrectiveAction c) {
        if (!isAuditee(c)) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the assigned auditee can do this.");
    }

    private void requireReviewer(CorrectiveAction c) {
        if (!isReviewer(c)) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the auditor can do this.");
    }

    private static void requireStatus(CorrectiveAction c, CarStatus expected) {
        if (c.getStatus() != expected) {
            throw new StepException("This NC has moved on (it is now: " + c.getStatus().getLabel() + "). Refresh the page.");
        }
    }

    private static void requireComment(String comment, String message) {
        if (comment == null || comment.isBlank()) throw new StepException(message);
    }

    private CarAttachment attachment(CorrectiveAction c, Long fileId) {
        CarAttachment a = attachments.findById(fileId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (!a.getAction().getId().equals(c.getId())) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        return a;
    }

    static String cleanFileName(String original) {
        String name = original == null ? "" : original;
        name = name.substring(Math.max(name.lastIndexOf('/'), name.lastIndexOf('\\')) + 1);
        name = name.replaceAll("[^A-Za-z0-9._() \\-]", "_").trim();
        if (name.isEmpty() || name.equals(".") || name.equals("..")) name = "evidence";
        return name.length() > 200 ? name.substring(name.length() - 200) : name;
    }

    static String extension(String name) {
        int dot = name.lastIndexOf('.');
        return dot < 0 ? "" : name.substring(dot + 1).toLowerCase(Locale.ROOT);
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
