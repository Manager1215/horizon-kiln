package net.minecraft.world.level.storage.loot.providers.number.floats;

/** Kiln's stand-in for {@code ConstantValue}: a number that is always {@code value} (a pool's bonus rolls, D-341). */
public record ConstantValue(float value) implements ContextFloatProvider {
    @Override
    public float getFloat(net.minecraft.world.level.storage.loot.LootContext context) {
        return value;
    }

    @Override
    public float getFloatUnsafe(net.minecraft.world.level.storage.loot.LootContext context) {
        return value;
    }

    public com.mojang.serialization.MapCodec<ConstantValue> codec() {
        kiln.Missing.called("net.minecraft.world.level.storage.loot.providers.number.floats.ConstantValue.codec");
        return kiln.Constants.mapCodec("net.minecraft.world.level.storage.loot.providers.number.floats.ConstantValue.codec");
    }

    public void validate(net.minecraft.world.level.storage.loot.ValidationContext context) {}
}
