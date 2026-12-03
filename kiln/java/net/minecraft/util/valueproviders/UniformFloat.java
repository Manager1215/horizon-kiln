package net.minecraft.util.valueproviders;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.RandomSource;

/** Kiln's stand-in for {@code UniformFloat}: any number from the least, included, to the most, not (D-254). */
public record UniformFloat(float min, float max) implements FloatProvider {
    public static final MapCodec<UniformFloat> MAP_CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.FLOAT.fieldOf("min_inclusive").forGetter(UniformFloat::min),
            Codec.FLOAT.fieldOf("max_exclusive").forGetter(UniformFloat::max)).apply(i, UniformFloat::new));

    public static UniformFloat of(float min, float max) {
        return new UniformFloat(min, max);
    }

    public float sample(RandomSource random) {
        return min + random.nextFloat() * (max - min);
    }

    public MapCodec<UniformFloat> codec() {
        return MAP_CODEC;
    }
}
