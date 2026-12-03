package net.fabricmc.fabric.api.client.rendering.v1;

import com.mojang.serialization.MapCodec;
import net.minecraft.client.renderer.texture.atlas.SpriteSource;
import net.minecraft.resources.Identifier;

/**
 * Kiln's stand-in for Fabric's {@code SpriteSourceRegistry}: the kinds of sprite source a mod adds to the texture
 * atlases' JSON (Snow! Real Magic! at start). Horizon builds its atlases from the resources itself, so Kiln keeps the
 * codecs and reads none (D-282).
 */
public final class SpriteSourceRegistry {
    private static final java.util.Map<Identifier, MapCodec<? extends SpriteSource>> SOURCES =
        new java.util.concurrent.ConcurrentHashMap<>();

    private SpriteSourceRegistry() {
    }

    public static void register(Identifier id, MapCodec<? extends SpriteSource> codec) {
        java.util.Objects.requireNonNull(id, "id");
        java.util.Objects.requireNonNull(codec, "codec");
        if (SOURCES.putIfAbsent(id, codec) != null) {
            throw new IllegalArgumentException("Sprite source " + id + " is already registered");
        }
    }
}
