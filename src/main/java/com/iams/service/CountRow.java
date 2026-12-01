package com.iams.service;

/** A label with a count, used by the reports. (Long, not long, so JPQL "select new" matches count().) */
public record CountRow(String label, Long count) {

    /** Percentage of the largest value in a set, for drawing bars. */
    public long percentOf(long max) {
        return max == 0 || count == null ? 0 : Math.round(count * 100.0 / max);
    }
}
