package com.iams.web.sop;

import com.iams.domain.Department;
import com.iams.domain.DocumentType;
import com.iams.domain.Employee;
import com.iams.domain.EmployeeStatus;
import com.iams.domain.SopDocument;
import com.iams.domain.SopStatus;
import com.iams.repo.DepartmentRepository;
import com.iams.repo.EmployeeRepository;
import com.iams.repo.SopDocumentRepository;
import com.iams.service.ExcelExportService;
import com.iams.service.SopService;
import com.iams.service.SopService.SopException;
import com.iams.web.crud.Column;
import java.time.LocalDate;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Document control: upload SOPs, issue new revisions, edit details, withdraw and reinstate. */
@Controller
@RequestMapping("/sop-manage")
public class SopManageController {

    private final SopDocumentRepository sops;
    private final SopService service;
    private final DepartmentRepository departments;
    private final EmployeeRepository employees;
    private final ExcelExportService excel;

    public SopManageController(SopDocumentRepository sops, SopService service, DepartmentRepository departments,
                               EmployeeRepository employees, ExcelExportService excel) {
        this.sops = sops;
        this.service = service;
        this.departments = departments;
        this.employees = employees;
        this.excel = excel;
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute("docs", sops.findAllByOrderByDocNo());
        return "sops/manage";
    }

    @GetMapping("/new")
    public String create(Model model) {
        Map<String, String> f = new LinkedHashMap<>();
        f.put("type", DocumentType.SOP.name());
        f.put("revision", "1");
        f.put("effectiveDate", LocalDate.now().toString());
        f.put("reviewDate", LocalDate.now().plusYears(1).toString());
        return form(null, f, Map.of(), model);
    }

    @PostMapping("/new")
    public String saveNew(@RequestParam Map<String, String> params, @RequestParam(required = false) MultipartFile file,
                          Model model, RedirectAttributes redirect) {
        Map<String, String> errors = validateDetails(params, null);
        String revision = params.getOrDefault("revision", "").strip();
        LocalDate effective = date(params.get("effectiveDate"));
        if (revision.isEmpty()) errors.put("revision", "Give the revision, e.g. 1 or A.");
        else if (revision.length() > 20) errors.put("revision", "Keep the revision under 20 characters.");
        if (effective == null) errors.put("effectiveDate", "Give the effective date.");
        if (file == null || file.isEmpty()) errors.put("file", "Choose the PDF or Word file.");
        if (!errors.isEmpty()) return form(null, params, errors, model);
        SopDocument d = new SopDocument();
        applyDetails(d, params);
        try {
            d = service.create(d, file, revision, effective, params.get("changeNote"));
        } catch (SopException e) {
            errors.put("file", e.getMessage());
            return form(null, params, errors, model);
        }
        redirect.addFlashAttribute("message", d.getDocNo() + " uploaded.");
        return "redirect:/sops?doc=" + d.getId();
    }

    @GetMapping("/{id}")
    public String edit(@PathVariable Long id, Model model) {
        SopDocument d = load(id);
        Map<String, String> f = new LinkedHashMap<>();
        f.put("docNo", d.getDocNo());
        f.put("title", d.getTitle());
        f.put("type", d.getType().name());
        f.put("departmentId", d.getDepartment() == null ? "" : String.valueOf(d.getDepartment().getId()));
        f.put("ownerId", d.getOwner() == null ? "" : String.valueOf(d.getOwner().getId()));
        f.put("summary", d.getSummary() == null ? "" : d.getSummary());
        f.put("reviewDate", d.getReviewDate() == null ? "" : d.getReviewDate().toString());
        return form(d, f, Map.of(), model);
    }

    @PostMapping("/{id}")
    public String saveExisting(@PathVariable Long id, @RequestParam Map<String, String> params, Model model,
                               RedirectAttributes redirect) {
        SopDocument d = load(id);
        Map<String, String> errors = validateDetails(params, d);
        if (!errors.isEmpty()) return form(d, params, errors, model);
        applyDetails(d, params);
        d.setUpdatedAt(Instant.now());
        sops.save(d);
        redirect.addFlashAttribute("message", d.getDocNo() + " updated.");
        return "redirect:/sop-manage";
    }

    @GetMapping("/{id}/revise")
    public String reviseForm(@PathVariable Long id, Model model) {
        SopDocument d = load(id);
        Map<String, String> f = new LinkedHashMap<>();
        f.put("revision", nextRevision(d.getCurrent() == null ? null : d.getCurrent().getRevision()));
        f.put("effectiveDate", LocalDate.now().toString());
        return reviseView(d, f, Map.of(), model);
    }

    @PostMapping("/{id}/revise")
    public String revise(@PathVariable Long id, @RequestParam Map<String, String> params,
                         @RequestParam(required = false) MultipartFile file, Model model, RedirectAttributes redirect) {
        SopDocument d = load(id);
        Map<String, String> errors = new LinkedHashMap<>();
        String revision = params.getOrDefault("revision", "").strip();
        LocalDate effective = date(params.get("effectiveDate"));
        String note = params.getOrDefault("changeNote", "");
        if (revision.isEmpty()) errors.put("revision", "Give the new revision.");
        else if (revision.length() > 20) errors.put("revision", "Keep the revision under 20 characters.");
        if (effective == null) errors.put("effectiveDate", "Give the effective date.");
        if (note.isBlank()) errors.put("changeNote", "Say what changed in this revision.");
        else if (note.length() > 1000) errors.put("changeNote", "Keep this under 1,000 characters.");
        if (file == null || file.isEmpty()) errors.put("file", "Choose the PDF or Word file.");
        if (errors.isEmpty()) {
            try {
                service.revise(id, file, revision, effective, note);
                redirect.addFlashAttribute("message", d.getDocNo() + " revision " + revision + " issued. The previous revision is kept in the history.");
                return "redirect:/sops?doc=" + id;
            } catch (SopException e) {
                errors.put("file", e.getMessage());
            }
        }
        return reviseView(d, params, errors, model);
    }

    @PostMapping("/{id}/withdraw")
    public String withdraw(@PathVariable Long id, RedirectAttributes redirect) {
        service.setStatus(id, SopStatus.OBSOLETE);
        redirect.addFlashAttribute("message", "Document withdrawn. It no longer appears in the SOP library.");
        return "redirect:/sop-manage";
    }

    @PostMapping("/{id}/reinstate")
    public String reinstate(@PathVariable Long id, RedirectAttributes redirect) {
        service.setStatus(id, SopStatus.ACTIVE);
        redirect.addFlashAttribute("message", "Document reinstated.");
        return "redirect:/sop-manage";
    }

    @GetMapping("/export")
    public ResponseEntity<byte[]> export() {
        List<Column<SopDocument>> columns = List.of(
            Column.<SopDocument>of("Document no.", SopDocument::getDocNo),
            Column.<SopDocument>of("Title", SopDocument::getTitle),
            Column.<SopDocument>of("Type", SopDocument::getType),
            Column.<SopDocument>of("Department", SopDocument::getDepartmentName),
            Column.<SopDocument>of("Owner", d -> d.getOwner() == null ? null : d.getOwner().getFullName()),
            Column.<SopDocument>of("Revision", d -> d.getCurrent() == null ? null : d.getCurrent().getRevision()),
            Column.<SopDocument>of("Effective", d -> d.getCurrent() == null ? null : d.getCurrent().getEffectiveDate()),
            Column.<SopDocument>of("Review due", SopDocument::getReviewDate),
            Column.<SopDocument>of("Review overdue", SopDocument::isReviewOverdue),
            Column.<SopDocument>of("Status", SopDocument::getStatus),
            Column.<SopDocument>of("Format", d -> d.getCurrent() == null ? null : d.getCurrent().getFormat()));
        return excel.download("Document register", columns, sops.findAllByOrderByDocNo());
    }

    // ---- helpers --------------------------------------------------------------------------------

    private String form(SopDocument d, Map<String, String> f, Map<String, String> errors, Model model) {
        model.addAttribute("doc", d);
        model.addAttribute("f", f);
        model.addAttribute("errors", errors);
        model.addAttribute("types", DocumentType.values());
        model.addAttribute("departments", departments.findAll(Sort.by("name")));
        model.addAttribute("owners", employees.findByStatusOrderByFirstName(EmployeeStatus.ACTIVE));
        return "sops/form";
    }

    private String reviseView(SopDocument d, Map<String, String> f, Map<String, String> errors, Model model) {
        model.addAttribute("doc", d);
        model.addAttribute("f", f);
        model.addAttribute("errors", errors);
        return "sops/revise";
    }

    private Map<String, String> validateDetails(Map<String, String> p, SopDocument existing) {
        Map<String, String> errors = new LinkedHashMap<>();
        String docNo = p.getOrDefault("docNo", "").strip();
        String title = p.getOrDefault("title", "").strip();
        if (docNo.isEmpty()) errors.put("docNo", "Give the document number, e.g. SOP-QA-001.");
        else if (docNo.length() > 40) errors.put("docNo", "Keep the document number under 40 characters.");
        else if ((existing == null || !existing.getDocNo().equals(docNo)) && sops.existsByDocNo(docNo)) {
            errors.put("docNo", "That document number is already used.");
        }
        if (title.isEmpty()) errors.put("title", "Give the title.");
        else if (title.length() > 200) errors.put("title", "Keep the title under 200 characters.");
        if (p.getOrDefault("summary", "").length() > 1000) errors.put("summary", "Keep the summary under 1,000 characters.");
        try {
            DocumentType.valueOf(p.getOrDefault("type", ""));
        } catch (IllegalArgumentException e) {
            errors.put("type", "Choose a document type.");
        }
        if (!p.getOrDefault("reviewDate", "").isBlank() && date(p.get("reviewDate")) == null) {
            errors.put("reviewDate", "Enter a valid date.");
        }
        return errors;
    }

    private void applyDetails(SopDocument d, Map<String, String> p) {
        d.setDocNo(p.get("docNo").strip());
        d.setTitle(p.get("title").strip());
        d.setType(DocumentType.valueOf(p.get("type")));
        d.setDepartment(id(p.get("departmentId")) == null ? null
                : departments.findById(id(p.get("departmentId"))).orElse(null));
        d.setOwner(id(p.get("ownerId")) == null ? null : employees.findById(id(p.get("ownerId"))).orElse(null));
        String summary = p.getOrDefault("summary", "").strip();
        d.setSummary(summary.isEmpty() ? null : summary);
        d.setReviewDate(date(p.get("reviewDate")));
    }

    private SopDocument load(Long id) {
        return sops.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    private static LocalDate date(String s) {
        if (s == null || s.isBlank()) return null;
        try {
            return LocalDate.parse(s.strip());
        } catch (java.time.format.DateTimeParseException e) {
            return null;
        }
    }

    private static Long id(String s) {
        if (s == null || s.isBlank()) return null;
        try {
            return Long.valueOf(s.strip());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** Suggests the next revision: 3 after 2, B after A, otherwise blank. */
    static String nextRevision(String current) {
        if (current == null) return "1";
        String c = current.strip();
        if (c.matches("\\d+")) return String.valueOf(Integer.parseInt(c) + 1);
        if (c.matches("[A-Ya-y]")) return String.valueOf((char) (c.charAt(0) + 1));
        return "";
    }

}
