package net.minecraft.client.renderer.texture.atlas.sources;

import net.minecraft.client.renderer.texture.atlas.SpriteSource;

/**
 * Kiln's stand-in for the game's {@code DirectoryLister} (D-309): an atlas's sprite source, every texture under a
 * folder. Its data only: the atlases are Horizon's (in Rust), so {@code run} lists nothing and says so once. BCLib's
 * client adds one for the blocks' atlas at start (its class was missing: BCLib and BetterEnd stopped there).
 */
public record DirectoryLister(String sourcePath, String idPrefix) implements SpriteSource {
    @Override
    public void run(net.minecraft.server.packs.resources.ResourceManager resources, SpriteSource.Output output) {
        kiln.Missing.called("net.minecraft.client.renderer.texture.atlas.sources.DirectoryLister.run");
    }

    @Override
    public com.mojang.serialization.MapCodec<DirectoryLister> codec() {
        kiln.Missing.called("net.minecraft.client.renderer.texture.atlas.sources.DirectoryLister.codec");
        return null;
    }
}
