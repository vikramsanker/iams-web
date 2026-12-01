package com.iams.web.crud;

import com.iams.domain.BaseEntity;
import com.iams.domain.Labelled;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.function.Function;

public record Option(String value, String label) {

    public static <E extends BaseEntity> List<Option> of(Collection<E> entities, Function<E, String> label) {
        return entities.stream().map(e -> new Option(String.valueOf(e.getId()), label.apply(e))).toList();
    }

    public static <E extends Enum<E> & Labelled> List<Option> of(Class<E> type) {
        return Arrays.stream(type.getEnumConstants()).map(e -> new Option(e.name(), e.getLabel())).toList();
    }
}
