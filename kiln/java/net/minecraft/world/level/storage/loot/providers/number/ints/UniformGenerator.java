package net.minecraft.world.level.storage.loot.providers.number.ints;

import net.minecraft.core.Holder;

/** Kiln's stand-in for {@code UniformGenerator}: a whole number from {@code min} to {@code max} (kiln.GameLoot, D-341). */
public record UniformGenerator(Holder<ContextIntProvider> min, Holder<ContextIntProvider> max)
        implements ContextIntProvider {
    @Override
    public int kiln$min() {
        return min.value().kiln$min();
    }

    @Override
    public int kiln$max() {
        return max.value().kiln$max();
    }
}
