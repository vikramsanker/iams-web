package com.iams.domain;

/** Where a nonconformity (corrective action request) is in its life cycle. */
public enum CarStatus implements Labelled {
    DRAFT("Draft (audit in progress)", "grey"),
    RAISED("Awaiting auditee response", "amber"),
    RESPONSE_SUBMITTED("Response under review", "blue"),
    ACTION_IN_PROGRESS("Actions in progress", "amber"),
    EVIDENCE_SUBMITTED("Evidence under verification", "blue"),
    CLOSED("Closed", "green"),
    CANCELLED("Cancelled", "grey");

    private final String label;
    private final String tone;

    CarStatus(String label, String tone) {
        this.label = label;
        this.tone = tone;
    }

    @Override public String getLabel() { return label; }
    /** CSS tag colour for this status. */
    public String getTone() { return tone; }
    public boolean isOpen() { return this != DRAFT && this != CLOSED && this != CANCELLED; }
}
