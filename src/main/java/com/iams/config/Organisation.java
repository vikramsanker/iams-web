package com.iams.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** The organisation using IAMS, shown in the header and sign-in page. Set with IAMS_ORG_NAME. */
@Component
public class Organisation {

    private final String name;

    public Organisation(@Value("${iams.organisation.name:}") String name) {
        this.name = name == null || name.isBlank() ? null : name.strip();
    }

    public String getName() { return name; }
}
