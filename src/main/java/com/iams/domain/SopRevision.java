package com.iams.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDate;

/** One issued version of an SOP, with its file (PDF or Word). */
@Entity
@Table(name = "sop_revision")
public class SopRevision extends BaseEntity {

    public static final String PDF = "application/pdf";
    public static final String DOCX = "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
    public static final String DOC = "application/msword";

    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "sop_id") private SopDocument sop;
    @Column(nullable = false, length = 20) private String revision;
    @Column(name = "effective_date", nullable = false) private LocalDate effectiveDate;
    @Column(name = "change_note", length = 1000) private String changeNote;
    @Column(name = "file_name", nullable = false, length = 255) private String fileName;
    @Column(name = "content_type", nullable = false, length = 100) private String contentType;
    @Column(name = "size_bytes", nullable = false) private long sizeBytes;
    @Column(name = "uploaded_by", nullable = false, length = 150) private String uploadedBy;
    @Column(name = "uploaded_at", nullable = false) private Instant uploadedAt;

    @OneToOne(fetch = FetchType.LAZY, optional = false, cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "content_id")
    private FileContent content;

    public boolean isPdf() { return PDF.equals(contentType); }
    public String getFormat() { return isPdf() ? "PDF" : "Word"; }

    public String getSizeLabel() {
        if (sizeBytes < 1024 * 1024) return Math.max(1, Math.round(sizeBytes / 1024.0)) + " KB";
        return String.format("%.1f MB", sizeBytes / (1024.0 * 1024.0));
    }

    public SopDocument getSop() { return sop; }
    public void setSop(SopDocument sop) { this.sop = sop; }
    public String getRevision() { return revision; }
    public void setRevision(String revision) { this.revision = revision; }
    public LocalDate getEffectiveDate() { return effectiveDate; }
    public void setEffectiveDate(LocalDate effectiveDate) { this.effectiveDate = effectiveDate; }
    public String getChangeNote() { return changeNote; }
    public void setChangeNote(String changeNote) { this.changeNote = changeNote; }
    public String getFileName() { return fileName; }
    public void setFileName(String fileName) { this.fileName = fileName; }
    public String getContentType() { return contentType; }
    public void setContentType(String contentType) { this.contentType = contentType; }
    public long getSizeBytes() { return sizeBytes; }
    public void setSizeBytes(long sizeBytes) { this.sizeBytes = sizeBytes; }
    public String getUploadedBy() { return uploadedBy; }
    public void setUploadedBy(String uploadedBy) { this.uploadedBy = uploadedBy; }
    public Instant getUploadedAt() { return uploadedAt; }
    public void setUploadedAt(Instant uploadedAt) { this.uploadedAt = uploadedAt; }
    public FileContent getContent() { return content; }
    public void setContent(FileContent content) { this.content = content; }
}
