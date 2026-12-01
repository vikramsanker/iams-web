package com.iams.domain;

import jakarta.persistence.*;
import java.time.Instant;

/** A closure-evidence file. The bytes live in {@link FileContent} so lists don't load them. */
@Entity
@Table(name = "car_attachment")
public class CarAttachment extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "action_id")
    private CorrectiveAction action;

    @Column(name = "file_name", nullable = false, length = 255) private String fileName;
    @Column(name = "content_type", nullable = false, length = 100) private String contentType;
    @Column(name = "size_bytes", nullable = false) private long sizeBytes;
    @Column(name = "uploaded_by", nullable = false, length = 150) private String uploadedBy;
    @Column(name = "uploaded_at", nullable = false) private Instant uploadedAt;
    /** True once the auditee has submitted it for verification; before that they may remove it. */
    @Column(nullable = false) private boolean submitted;

    @OneToOne(fetch = FetchType.LAZY, optional = false, cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "content_id")
    private FileContent content;

    public String getSizeLabel() {
        if (sizeBytes < 1024) return sizeBytes + " B";
        if (sizeBytes < 1024 * 1024) return Math.round(sizeBytes / 1024.0) + " KB";
        return String.format("%.1f MB", sizeBytes / (1024.0 * 1024.0));
    }

    public CorrectiveAction getAction() { return action; }
    public void setAction(CorrectiveAction action) { this.action = action; }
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
    public boolean isSubmitted() { return submitted; }
    public void setSubmitted(boolean submitted) { this.submitted = submitted; }
    public FileContent getContent() { return content; }
    public void setContent(FileContent content) { this.content = content; }
}
