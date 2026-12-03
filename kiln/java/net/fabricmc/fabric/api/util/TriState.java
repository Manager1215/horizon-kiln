package net.fabricmc.fabric.api.util;

import java.util.Optional;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

/**
 * Kiln's stand-in for Fabric's {@code TriState}: true, false, or no answer ({@link #DEFAULT}), as Fabric's permission
 * checks give it (D-281): a mod asks, and with no answer falls back to its own (an operator level).
 */
public enum TriState implements net.minecraft.util.StringRepresentable {
    FALSE, DEFAULT, TRUE;

    public static TriState of(boolean value) {
        return value ? TRUE : FALSE;
    }

    public static TriState of(Boolean value) {
        return value == null ? DEFAULT : of(value.booleanValue());
    }

    public boolean get() {
        return this == TRUE;
    }

    public Boolean getBoxed() {
        return this == DEFAULT ? null : get();
    }

    public boolean orElse(boolean value) {
        return this == DEFAULT ? value : get();
    }

    public boolean orElseGet(BooleanSupplier supplier) {
        return this == DEFAULT ? supplier.getAsBoolean() : get();
    }

    public <T> Optional<T> map(BooleanFunction<? extends T> mapper) {
        return this == DEFAULT ? Optional.empty() : Optional.ofNullable(mapper.apply(get()));
    }

    public <X extends Throwable> boolean orElseThrow(Supplier<X> exception) throws X {
        if (this == DEFAULT) {
            throw exception.get();
        }
        return get();
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(java.util.Locale.ROOT);
    }
}
