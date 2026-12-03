package net.minecraft;

import java.util.Collection;
import java.util.function.Function;
import java.util.function.Supplier;

/** Kiln's stand-in for {@code Optionull}: a function of a value that may be null (Resourceful Config's titles). */
public class Optionull {
    public Optionull() {}

    public static <T, R> R map(T value, Function<T, R> f) {
        return value == null ? null : f.apply(value);
    }

    public static <T, R> R mapOrDefault(T value, Function<T, R> f, R otherwise) {
        return value == null ? otherwise : f.apply(value);
    }

    public static <T, R> R mapOrElse(T value, Function<T, R> f, Supplier<R> otherwise) {
        return value == null ? otherwise.get() : f.apply(value);
    }

    public static <T> T first(Collection<T> values) {
        return values.isEmpty() ? null : values.iterator().next();
    }

    public static <T> T firstOrDefault(Collection<T> values, T otherwise) {
        return values.isEmpty() ? otherwise : values.iterator().next();
    }

    public static <T> T firstOrElse(Collection<T> values, Supplier<T> otherwise) {
        return values.isEmpty() ? otherwise.get() : values.iterator().next();
    }

    public static <T> boolean isNullOrEmpty(T[] values) {
        return values == null || values.length == 0;
    }
}
