package com.iams.domain;

public enum DocumentType implements Labelled {
    POLICY("Policy"),
    SOP("Standard operating procedure"),
    WORK_INSTRUCTION("Work instruction"),
    MANUAL("Manual"),
    FORM("Form or template"),
    OTHER("Other");

    private final String label;
    DocumentType(String label) { this.label = label; }
    @Override public String getLabel() { return label; }
}
