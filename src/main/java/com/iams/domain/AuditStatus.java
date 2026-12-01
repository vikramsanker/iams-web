package com.iams.domain;

public enum AuditStatus implements Labelled {
    NOT_STARTED("Not started"),
    IN_PROGRESS("In progress"),
    COMPLETED("Completed"),
    CANCELLED("Cancelled");

    private final String label;
    AuditStatus(String label) { this.label = label; }
    @Override public String getLabel() { return label; }
}
