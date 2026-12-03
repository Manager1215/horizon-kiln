package net.minecraft.util.valueproviders;

import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;

/** Kiln's stand-in for {@code FloatProviders}: as {@link IntProviders}, for floats (D-343). */
public class FloatProviders {
    private static final Codec<FloatProvider> TYPED = net.minecraft.resources.Identifier.CODEC.dispatch(
            provider -> provider instanceof UniformFloat
                    ? net.minecraft.resources.Identifier.withDefaultNamespace("uniform")
                    : net.minecraft.resources.Identifier.withDefaultNamespace("constant"),
            FloatProviders::typed);
    public static final Codec<FloatProvider> CODEC = Codec.either(Codec.FLOAT, TYPED).xmap(
            either -> either.map(ConstantFloat::of, provider -> provider),
            provider -> provider instanceof ConstantFloat constant ? Either.left(constant.value()) : Either.right(provider));

    public FloatProviders() {}

    public static Codec<FloatProvider> codec(float min, float max) {
        return CODEC.validate(provider -> provider.min() < min
                ? DataResult.error(() -> "Value provider too low: " + min + " [" + provider.min() + "-" + provider.max() + "]")
                : provider.max() > max
                        ? DataResult.error(() -> "Value provider too high: " + max + " [" + provider.min() + "-" + provider.max() + "]")
                        : DataResult.success(provider));
    }

    private static com.mojang.serialization.MapCodec<? extends FloatProvider> typed(net.minecraft.resources.Identifier id) {
        if ("uniform".equals(id.getPath())) {
            return UniformFloat.MAP_CODEC;
        }
        return ConstantFloat.MAP_CODEC;
    }
}
