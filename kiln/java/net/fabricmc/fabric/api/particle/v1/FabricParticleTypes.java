package net.fabricmc.fabric.api.particle.v1;

import com.mojang.serialization.MapCodec;
import java.util.function.Function;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;

/**
 * Kiln's stand-in for the Fabric API's {@code FabricParticleTypes}: a mod's own particle types, made for it to
 * register (never null, so a mod's client can register a provider for each).
 */
public final class FabricParticleTypes {
    private FabricParticleTypes() {}

    public static SimpleParticleType simple() {
        return simple(false);
    }

    public static SimpleParticleType simple(boolean alwaysSpawn) {
        return new SimpleParticleType(alwaysSpawn) {};
    }

    public static <T extends ParticleOptions> ParticleType<T> complex(
            MapCodec<T> codec, StreamCodec<? super RegistryFriendlyByteBuf, T> packetCodec) {
        return complex(false, codec, packetCodec);
    }

    public static <T extends ParticleOptions> ParticleType<T> complex(
            boolean alwaysSpawn, MapCodec<T> codec, StreamCodec<? super RegistryFriendlyByteBuf, T> packetCodec) {
        return complex(alwaysSpawn, type -> codec, type -> packetCodec);
    }

    public static <T extends ParticleOptions> ParticleType<T> complex(
            boolean alwaysSpawn,
            Function<ParticleType<T>, MapCodec<T>> codecGetter,
            Function<ParticleType<T>, StreamCodec<? super RegistryFriendlyByteBuf, T>> packetCodecGetter) {
        return new Complex<>(alwaysSpawn, codecGetter, packetCodecGetter);
    }

    /** A particle type with its own options' codecs, as the game's {@code ParticleType.codec()}/{@code streamCodec()}. */
    private static final class Complex<T extends ParticleOptions> extends ParticleType<T> {
        private final MapCodec<T> codec;
        private final StreamCodec<? super RegistryFriendlyByteBuf, T> streamCodec;

        Complex(boolean alwaysSpawn, Function<ParticleType<T>, MapCodec<T>> codec,
                Function<ParticleType<T>, StreamCodec<? super RegistryFriendlyByteBuf, T>> streamCodec) {
            super(alwaysSpawn);
            this.codec = codec.apply(this);
            this.streamCodec = streamCodec.apply(this);
        }

        public MapCodec<T> codec() {
            return codec;
        }

        @SuppressWarnings("unchecked")
        public StreamCodec<? super RegistryFriendlyByteBuf, T> streamCodec() {
            return streamCodec;
        }
    }
}
