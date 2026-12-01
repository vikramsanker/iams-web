package com.iams.domain;

import jakarta.persistence.*;
import java.time.Instant;

/** One step in a nonconformity's history: who did what, when, and why. */
@Entity
@Table(name = "car_event")
public class CarEvent extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "action_id")
    private CorrectiveAction action;

    @Column(name = "event_at", nullable = false) private Instant at;
    @Column(name = "actor", nullable = false, length = 150) private String actor;
    @Column(name = "event_type", nullable = false, length = 40) private String type;
    @Enumerated(EnumType.STRING) @Column(name = "to_status", length = 25) private CarStatus toStatus;
    @Column(length = 2000) private String comment;

    public static final String CREATED = "CREATED";
    public static final String RAISED = "RAISED";
    public static final String RESPONSE_SUBMITTED = "RESPONSE_SUBMITTED";
    public static final String RESPONSE_ACCEPTED = "RESPONSE_ACCEPTED";
    public static final String RESPONSE_RETURNED = "RESPONSE_RETURNED";
    public static final String FILE_ADDED = "FILE_ADDED";
    public static final String FILE_REMOVED = "FILE_REMOVED";
    public static final String EVIDENCE_SUBMITTED = "EVIDENCE_SUBMITTED";
    public static final String EVIDENCE_REJECTED = "EVIDENCE_REJECTED";
    public static final String CLOSED = "CLOSED";
    public static final String REASSIGNED = "REASSIGNED";
    public static final String CANCELLED = "CANCELLED";

    public String getTypeLabel() {
        return switch (type) {
            case CREATED -> "Raised from audit finding (draft)";
            case RAISED -> "Issued to auditee";
            case RESPONSE_SUBMITTED -> "Root cause and actions submitted";
            case RESPONSE_ACCEPTED -> "Response accepted";
            case RESPONSE_RETURNED -> "Response returned for rework";
            case FILE_ADDED -> "Evidence file added";
            case FILE_REMOVED -> "Evidence file removed";
            case EVIDENCE_SUBMITTED -> "Closure evidence submitted";
            case EVIDENCE_REJECTED -> "Evidence rejected";
            case CLOSED -> "Verified and closed";
            case REASSIGNED -> "Reassigned";
            case CANCELLED -> "Cancelled";
            default -> type;
        };
    }

    /** Whether this step sent the NC backwards, for highlighting in the history. */
    public boolean isSetback() {
        return RESPONSE_RETURNED.equals(type) || EVIDENCE_REJECTED.equals(type);
    }

    public CorrectiveAction getAction() { return action; }
    public void setAction(CorrectiveAction action) { this.action = action; }
    public Instant getAt() { return at; }
    public void setAt(Instant at) { this.at = at; }
    public String getActor() { return actor; }
    public void setActor(String actor) { this.actor = actor; }
    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
    public CarStatus getToStatus() { return toStatus; }
    public void setToStatus(CarStatus toStatus) { this.toStatus = toStatus; }
    public String getComment() { return comment; }
    public void setComment(String comment) { this.comment = comment; }
}
