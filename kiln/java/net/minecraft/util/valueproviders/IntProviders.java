package net.minecraft.util.valueproviders;

import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;

/**
 * Kiln's stand-in for {@code IntProviders}: how data writes an int provider (D-343). A plain number is a constant; an
 * object has a {@code type}, of the two Kiln has: {@code minecraft:constant} and {@code minecraft:uniform}.
 */
public class IntProviders {
    private static final Codec<IntProvider> TYPED = net.minecraft.resources.Identifier.CODEC.dispatch(
            provider -> provider instanceof UniformInt
                    ? net.minecraft.resources.Identifier.withDefaultNamespace("uniform")
                    : net.minecraft.resources.Identifier.withDefaultNamespace("constant"),
            IntProviders::typed);
    public static final Codec<IntProvider> CODEC = Codec.either(Codec.INT, TYPED).xmap(
            either -> either.map(ConstantInt::of, provider -> provider),
            provider -> provider instanceof ConstantInt constant ? Either.left(constant.value()) : Either.right(provider));
    public static final Codec<IntProvider> NON_NEGATIVE_CODEC = codec(0, Integer.MAX_VALUE);
    public static final Codec<IntProvider> POSITIVE_CODEC = codec(1, Integer.MAX_VALUE);

    public IntProviders() {}

    public static Codec<IntProvider> codec(int min, int max) {
        return CODEC.validate(provider -> provider.minInclusive() < min
                ? DataResult.error(() -> "Value provider too low: " + min + " [" + provider.minInclusive() + "-" + provider.maxInclusive() + "]")
                : provider.maxInclusive() > max
                        ? DataResult.error(() -> "Value provider too high: " + max + " [" + provider.minInclusive() + "-" + provider.maxInclusive() + "]")
                        : DataResult.success(provider));
    }

    private static com.mojang.serialization.MapCodec<? extends IntProvider> typed(net.minecraft.resources.Identifier id) {
        if ("uniform".equals(id.getPath())) {
            return UniformInt.MAP_CODEC;
        }
        return ConstantInt.MAP_CODEC;
    }
}
