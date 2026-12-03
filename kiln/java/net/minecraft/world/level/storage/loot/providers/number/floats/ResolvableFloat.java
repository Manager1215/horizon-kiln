package net.minecraft.world.level.storage.loot.providers.number.floats;

import net.minecraft.world.level.storage.loot.LootContext;

/** Kiln's stand-in for {@code ResolvableFloat}: a number worked out in a loot context (a fuel's speed). */
public interface ResolvableFloat {
    float get(LootContext context, float fallback);

    /** The number {@code stack}'s component of {@code type} gives through {@code getter}, or {@code fallback}. */
    static <T> float getFromItem(net.minecraft.world.item.ItemStack stack,
            net.minecraft.core.component.DataComponentType<T> type,
            java.util.function.Function<T, ResolvableFloat> getter, LootContext context, float fallback) {
        T component = stack.get(type);
        ResolvableFloat value = component == null ? null : getter.apply(component);
        return value == null ? fallback : value.get(context, fallback);
    }

    /** Kiln's own: always {@code value}. */
    static ResolvableFloat kiln$exactly(float value) {
        return (context, fallback) -> value;
    }

    /** One of the game's {@code context_float_provider} files, by its key (a fuel's speed, D-314). */
    static ResolvableFloat fromKey(net.minecraft.resources.ResourceKey<ContextFloatProvider> key) {
        return new Reference(key);
    }

    /** A number given in the data itself. */
    record Constant(float value) implements ResolvableFloat {
        @Override
        public float get(LootContext context, float fallback) {
            return value;
        }
    }

    /** One of the game's {@code context_float_provider} files, worked out from its resources (D-159, D-314). */
    record Reference(net.minecraft.resources.ResourceKey<ContextFloatProvider> key) implements ResolvableFloat {
        @Override
        public float get(LootContext context, float fallback) {
            return kiln.ClientComponents.resolveFloat(key.identifier(), context, fallback);
        }
    }
}
