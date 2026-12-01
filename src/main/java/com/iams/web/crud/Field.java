package com.iams.web.crud;

import com.iams.domain.BaseEntity;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;

/** One input on a generated form. */
public final class Field<T> {

    public enum Type { TEXT, TEXTAREA, EMAIL, DATE, NUMBER, SELECT, CHECKBOX }

    private final String name;
    private final String label;
    private final Type type;
    private final Function<T, ?> getter;
    private List<Option> options = List.of();
    private boolean required;
    private String help;

    private Field(String name, String label, Type type, Function<T, ?> getter) {
        this.name = name;
        this.label = label;
        this.type = type;
        this.getter = getter;
    }

    public static <T> Field<T> text(String name, String label, Function<T, ?> getter) { return new Field<>(name, label, Type.TEXT, getter); }
    public static <T> Field<T> textarea(String name, String label, Function<T, ?> getter) { return new Field<>(name, label, Type.TEXTAREA, getter); }
    public static <T> Field<T> email(String name, String label, Function<T, ?> getter) { return new Field<>(name, label, Type.EMAIL, getter); }
    public static <T> Field<T> date(String name, String label, Function<T, ?> getter) { return new Field<>(name, label, Type.DATE, getter); }
    public static <T> Field<T> number(String name, String label, Function<T, ?> getter) { return new Field<>(name, label, Type.NUMBER, getter); }
    public static <T> Field<T> checkbox(String name, String label, Function<T, ?> getter) { return new Field<>(name, label, Type.CHECKBOX, getter); }
    public static <T> Field<T> select(String name, String label, Function<T, ?> getter, List<Option> options) {
        Field<T> f = new Field<>(name, label, Type.SELECT, getter);
        f.options = options;
        return f;
    }

    public Field<T> required() { this.required = true; return this; }
    public Field<T> help(String help) { this.help = help; return this; }

    public String getName() { return name; }
    public String getLabel() { return label; }
    public Type getType() { return type; }
    public List<Option> getOptions() { return options; }
    public boolean isRequired() { return required; }
    public String getHelp() { return help; }

    /** The current value as the string an input expects (entity references become their id). */
    public String value(T item) {
        Object v = getter.apply(item);
        if (v == null) return "";
        if (v instanceof BaseEntity e) return e.getId() == null ? "" : String.valueOf(e.getId());
        if (v instanceof Enum<?> en) return en.name();
        return v.toString();
    }

    public boolean checked(T item) {
        return Boolean.TRUE.equals(getter.apply(item));
    }

    public boolean selected(T item, Option option) {
        return Objects.equals(value(item), option.value());
    }
}
