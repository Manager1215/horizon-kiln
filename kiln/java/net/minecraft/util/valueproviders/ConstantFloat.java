package net.minecraft.util.valueproviders;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import net.minecraft.util.RandomSource;

/** Kiln's stand-in for {@code ConstantFloat}: always the same number (D-254). */
public record ConstantFloat(float value) implements FloatProvider {
    public static final ConstantFloat ZERO = new ConstantFloat(0.0F);
    public static final MapCodec<ConstantFloat> MAP_CODEC =
            Codec.FLOAT.fieldOf("value").xmap(ConstantFloat::of, ConstantFloat::value);

    public static ConstantFloat of(float value) {
        return value == 0.0F ? ZERO : new ConstantFloat(value);
    }

    public float sample(RandomSource random) {
        return value;
    }

    public float min() {
        return value;
    }

    public float max() {
        return value;
    }

    public MapCodec<ConstantFloat> codec() {
        return MAP_CODEC;
    }
}
