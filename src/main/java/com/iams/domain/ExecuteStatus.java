package com.iams.domain;

public enum ExecuteStatus implements Labelled {
    PLANNED("Planned"),
    COMPLETED_BY_AUDITOR("Completed by auditor"),
    COMPLETED("Completed"),
    CANCELLED("Cancelled");

    private final String label;
    ExecuteStatus(String label) { this.label = label; }
    @Override public String getLabel() { return label; }
}
