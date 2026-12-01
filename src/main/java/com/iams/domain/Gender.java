package com.iams.domain;

public enum Gender implements Labelled {
    MALE("Male"),
    FEMALE("Female");

    private final String label;
    Gender(String label) { this.label = label; }
    @Override public String getLabel() { return label; }
}
