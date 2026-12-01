package com.iams.service;

import com.iams.domain.*;
import com.iams.repo.SopDocumentRepository;
import com.iams.security.CurrentUser;
import com.iams.security.IamsPrincipal;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

/** Storing, revising and reading controlled documents. */
@Service
@Transactional
public class SopService {

    private static final Logger log = LoggerFactory.getLogger(SopService.class);
    public static final long MAX_BYTES = 25L * 1024 * 1024;

    private final SopDocumentRepository sops;
    private final CurrentUser currentUser;

    public SopService(SopDocumentRepository sops, CurrentUser currentUser) {
        this.sops = sops;
        this.currentUser = currentUser;
    }

    /** A problem with what the user sent, with a message for them. */
    public static class SopException extends RuntimeException {
        public SopException(String message) { super(message); }
    }

    public boolean isController() {
        return currentUser.principal().map(p -> p.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals(Permission.DOCUMENT_CONTROL.getAuthority()))).orElse(false);
    }

    /** Withdrawn documents are visible only to document controllers. */
    @Transactional(readOnly = true)
    public SopDocument load(Long id) {
        SopDocument d = sops.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (d.getStatus() == SopStatus.OBSOLETE && !isController()) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        return d;
    }

    /** Superseded revisions are visible only to document controllers. */
    @Transactional(readOnly = true)
    public SopRevision revision(SopDocument d, Long revisionId) {
        SopRevision r = d.getRevisions().stream().filter(x -> x.getId().equals(revisionId)).findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (r != d.getCurrent() && !isController()) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        r.getContent().getData();
        return r;
    }

    public SopDocument create(SopDocument d, MultipartFile file, String revision, LocalDate effective, String note) {
        if (sops.existsByDocNo(d.getDocNo())) throw new SopException("Document number " + d.getDocNo() + " is already used.");
        Instant now = Instant.now();
        d.setCreatedAt(now);
        d.setUpdatedAt(now);
        d.getRevisions().add(newRevision(d, file, revision, effective, note));
        return sops.save(d);
    }

    public void revise(Long id, MultipartFile file, String revision, LocalDate effective, String note) {
        SopDocument d = load(id);
        if (d.getStatus() == SopStatus.OBSOLETE) throw new SopException("Reinstate the document before issuing a new revision.");
        if (d.getRevisions().stream().anyMatch(r -> r.getRevision().equalsIgnoreCase(revision.strip()))) {
            throw new SopException("Revision " + revision + " already exists for this document.");
        }
        d.getRevisions().add(0, newRevision(d, file, revision, effective, note));
        d.setUpdatedAt(Instant.now());
    }

    public void setStatus(Long id, SopStatus status) {
        SopDocument d = sops.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        d.setStatus(status);
        d.setUpdatedAt(Instant.now());
    }

    /** The document as HTML for the in-page viewer (Word files only). */
    @Transactional(readOnly = true)
    public String html(SopRevision r) {
        try {
            return WordToHtml.convert(r.getContent().getData(), SopRevision.DOCX.equals(r.getContentType()));
        } catch (IOException | RuntimeException e) {
            log.warn("Could not convert {} ({}) for viewing: {}", r.getFileName(), r.getId(), e.toString());
            return null;
        }
    }

    // ---- helpers --------------------------------------------------------------------------------

    private SopRevision newRevision(SopDocument d, MultipartFile file, String revision, LocalDate effective, String note) {
        if (file == null || file.isEmpty()) throw new SopException("Choose the document file to upload.");
        if (file.getSize() > MAX_BYTES) throw new SopException("Documents must be 25 MB or smaller.");
        String name = CorrectiveActionService.cleanFileName(file.getOriginalFilename());
        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        String type = detectType(name, bytes);
        FileContent content = new FileContent();
        content.setData(bytes);
        SopRevision r = new SopRevision();
        r.setSop(d);
        r.setRevision(revision.strip());
        r.setEffectiveDate(effective);
        r.setChangeNote(note == null || note.isBlank() ? null : note.strip());
        r.setFileName(name);
        r.setContentType(type);
        r.setSizeBytes(bytes.length);
        r.setUploadedBy(currentUser.principal().map(IamsPrincipal::getDisplayName).orElse("System"));
        r.setUploadedAt(Instant.now());
        r.setContent(content);
        return r;
    }

    /** Accepts only PDF and Word files, checking the file's actual contents as well as its name. */
    static String detectType(String fileName, byte[] bytes) {
        String ext = CorrectiveActionService.extension(fileName).toLowerCase(Locale.ROOT);
        boolean pdf = starts(bytes, new byte[] {'%', 'P', 'D', 'F'});
        boolean zip = starts(bytes, new byte[] {'P', 'K', 3, 4});
        boolean ole = starts(bytes, new byte[] {(byte) 0xD0, (byte) 0xCF, 0x11, (byte) 0xE0});
        if (ext.equals("pdf") && pdf) return SopRevision.PDF;
        if (ext.equals("docx") && zip) return SopRevision.DOCX;
        if (ext.equals("doc") && ole) return SopRevision.DOC;
        throw new SopException("Upload a PDF (.pdf) or Word (.docx or .doc) file.");
    }

    private static boolean starts(byte[] bytes, byte[] prefix) {
        return bytes.length >= prefix.length && Arrays.equals(Arrays.copyOf(bytes, prefix.length), prefix);
    }
}
