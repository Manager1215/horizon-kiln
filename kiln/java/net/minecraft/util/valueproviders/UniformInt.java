package net.minecraft.util.valueproviders;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.RandomSource;

/** Kiln's stand-in for {@code UniformInt}: any number from the least to the most, both included (D-254). */
public record UniformInt(int minInclusive, int maxInclusive) implements IntProvider {
    public static final MapCodec<UniformInt> MAP_CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.INT.fieldOf("min_inclusive").forGetter(UniformInt::minInclusive),
            Codec.INT.fieldOf("max_inclusive").forGetter(UniformInt::maxInclusive)).apply(i, UniformInt::new));

    public static UniformInt of(int minInclusive, int maxInclusive) {
        return new UniformInt(minInclusive, maxInclusive);
    }

    public int sample(RandomSource random) {
        return minInclusive + random.nextInt(maxInclusive - minInclusive + 1);
    }

    public MapCodec<UniformInt> codec() {
        return MAP_CODEC;
    }
}
