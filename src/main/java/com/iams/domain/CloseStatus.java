package com.iams.domain;

public enum CloseStatus implements Labelled {
    IN_PROGRESS("In progress"),
    CLOSED("Closed");

    private final String label;
    CloseStatus(String label) { this.label = label; }
    @Override public String getLabel() { return label; }
}
