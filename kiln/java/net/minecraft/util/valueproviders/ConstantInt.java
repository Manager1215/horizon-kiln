package net.minecraft.util.valueproviders;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import net.minecraft.util.RandomSource;

/** Kiln's stand-in for {@code ConstantInt}: always the same number (D-254). */
public record ConstantInt(int value) implements IntProvider {
    public static final ConstantInt ZERO = new ConstantInt(0);
    public static final MapCodec<ConstantInt> MAP_CODEC = Codec.INT.fieldOf("value").xmap(ConstantInt::of, ConstantInt::value);

    public static ConstantInt of(int value) {
        return value == 0 ? ZERO : new ConstantInt(value);
    }

    public int sample(RandomSource random) {
        return value;
    }

    public int minInclusive() {
        return value;
    }

    public int maxInclusive() {
        return value;
    }

    public MapCodec<ConstantInt> codec() {
        return MAP_CODEC;
    }
}
