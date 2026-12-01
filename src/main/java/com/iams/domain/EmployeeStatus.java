package com.iams.domain;

public enum EmployeeStatus implements Labelled {
    ACTIVE("Active"),
    RESIGNED("Resigned");

    private final String label;
    EmployeeStatus(String label) { this.label = label; }
    @Override public String getLabel() { return label; }
}
