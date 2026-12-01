package com.iams.web.sop;

import com.iams.domain.SopDocument;
import com.iams.domain.SopRevision;
import com.iams.domain.SopStatus;
import com.iams.repo.SopDocumentRepository;
import com.iams.service.SopService;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * The SOP library, open to everyone who can sign in. The list sits beside a frame; choosing a
 * document opens it in the frame: PDFs in the browser's own viewer, Word files converted to HTML.
 */
@Controller
@RequestMapping("/sops")
public class SopController {

    private final SopDocumentRepository sops;
    private final SopService service;

    public SopController(SopDocumentRepository sops, SopService service) {
        this.sops = sops;
        this.service = service;
    }

    @GetMapping
    public String index(@RequestParam(required = false) Long doc, Model model) {
        List<SopDocument> docs = sops.findByStatusOrderByDocNo(SopStatus.ACTIVE).stream()
                .filter(d -> d.getCurrent() != null).toList();
        // Grouped by department, organisation-wide documents first.
        Map<String, List<SopDocument>> groups = new LinkedHashMap<>();
        docs.stream().filter(d -> d.getDepartment() == null).forEach(d ->
                groups.computeIfAbsent(d.getDepartmentName(), k -> new java.util.ArrayList<>()).add(d));
        Map<String, List<SopDocument>> byDept = new TreeMap<>();
        docs.stream().filter(d -> d.getDepartment() != null).forEach(d ->
                byDept.computeIfAbsent(d.getDepartmentName(), k -> new java.util.ArrayList<>()).add(d));
        groups.putAll(byDept);
        model.addAttribute("groups", groups);
        model.addAttribute("count", docs.size());
        model.addAttribute("selected", doc);
        model.addAttribute("isController", service.isController());
        return "sops/index";
    }

    /** Shown in the frame before a document is chosen. */
    @GetMapping("/welcome")
    public String welcome() {
        return "sops/welcome";
    }

    @GetMapping("/{id}/view")
    public String view(@PathVariable Long id, Model model) {
        SopDocument d = service.load(id);
        return render(d, d.getCurrent(), model);
    }

    @GetMapping("/{id}/revisions/{revisionId}/view")
    public String viewRevision(@PathVariable Long id, @PathVariable Long revisionId, Model model) {
        SopDocument d = service.load(id);
        return render(d, service.revision(d, revisionId), model);
    }

    private String render(SopDocument d, SopRevision r, Model model) {
        model.addAttribute("doc", d);
        model.addAttribute("rev", r);
        model.addAttribute("superseded", r != d.getCurrent());
        if (!r.isPdf()) {
            model.addAttribute("html", service.html(r));
        }
        return "sops/view";
    }

    /** The original file. PDFs can be shown inline (in the frame); Word files are always downloaded. */
    @GetMapping("/{id}/revisions/{revisionId}/file")
    public ResponseEntity<byte[]> file(@PathVariable Long id, @PathVariable Long revisionId,
                                       @RequestParam(defaultValue = "false") boolean inline) {
        SopDocument d = service.load(id);
        SopRevision r = service.revision(d, revisionId);
        ContentDisposition disposition = (inline && r.isPdf() ? ContentDisposition.inline() : ContentDisposition.attachment())
                .filename(r.getFileName(), StandardCharsets.UTF_8).build();
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(r.getContentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .body(r.getContent().getData());
    }
}
