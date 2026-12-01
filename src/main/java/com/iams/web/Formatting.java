package com.iams.web;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** Used from templates as ${@fmt.dateTime(...)}. */
@Component("fmt")
public class Formatting {

    private final DateTimeFormatter formatter;

    public Formatting(@Value("${iams.timezone:}") String zone) {
        ZoneId id = zone == null || zone.isBlank() ? ZoneId.systemDefault() : ZoneId.of(zone);
        this.formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm").withZone(id);
    }

    public String dateTime(Instant instant) {
        return instant == null ? "" : formatter.format(instant);
    }
}
