package net.minecraft.world.level.storage.loot.providers.number.ints;

/** Kiln's stand-in for {@code ConstantValue}: a whole number that is always {@code value} (kiln.GameLoot, D-341). */
public record ConstantValue(int value) implements ContextIntProvider {
    @Override
    public int getInt(net.minecraft.world.level.storage.loot.LootContext context) {
        return value;
    }

    @Override
    public int kiln$min() {
        return value;
    }

    @Override
    public int kiln$max() {
        return value;
    }
}
