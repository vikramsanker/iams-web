package com.iams.web.crud;

import com.iams.domain.Labelled;
import java.util.function.Function;

/** A column in a list page and in its Excel export. */
public record Column<T>(String header, Function<T, ?> getter) {

    public static <T> Column<T> of(String header, Function<T, ?> getter) {
        return new Column<>(header, getter);
    }

    /** Value for display in a page. */
    public Object display(T row) {
        Object v = getter.apply(row);
        if (v instanceof Labelled l) return l.getLabel();
        if (v instanceof Boolean b) return b ? "Yes" : "No";
        return v;
    }
}
