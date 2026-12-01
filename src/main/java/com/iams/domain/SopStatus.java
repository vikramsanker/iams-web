package com.iams.domain;

public enum SopStatus implements Labelled {
    ACTIVE("In use"),
    OBSOLETE("Withdrawn");

    private final String label;
    SopStatus(String label) { this.label = label; }
    @Override public String getLabel() { return label; }
}
