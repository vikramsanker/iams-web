package com.iams.domain;

public enum FindingType implements Labelled {
    COMPLIANCE("Compliance"),
    NON_COMPLIANCE("Non-Compliance");

    private final String label;
    FindingType(String label) { this.label = label; }
    @Override public String getLabel() { return label; }
}
