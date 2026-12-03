package net.minecraft.client.renderer.texture;

import java.io.IOException;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;

/**
 * Kiln's stand-in for {@code ReloadableTexture}: a texture from a resource, read again when the resources reload, the
 * game's class between {@link AbstractTexture} and {@link SimpleTexture}. Mods' textures extend {@code SimpleTexture}
 * and their mixins pass them where the game takes a {@code ReloadableTexture} (GeckoLib's and AzureLib's animated
 * textures): the JVM's verifier wants that parent there (D-264). Kiln uploads nothing to the GPU: what a texture's
 * contents are applied to is the game's.
 */
public abstract class ReloadableTexture extends AbstractTexture {
    private final Identifier resourceId;

    public ReloadableTexture(Identifier resourceId) {
        this.resourceId = resourceId;
    }

    public Identifier resourceId() {
        return resourceId;
    }

    /** The game uploads the contents to the GPU; Kiln draws with the game's textures, so nothing happens here. */
    public void apply(TextureContents contents) {}

    /** The game sets the texture's sampler (blur, clamp) from its metadata; Kiln has no GPU texture. */
    protected void setSampler(TextureContents contents) {}

    /** The game uploads {@code image}; Kiln has no GPU texture. */
    protected void doLoad(com.mojang.blaze3d.platform.NativeImage image) {}

    public abstract TextureContents loadContents(ResourceManager resources) throws IOException;
}
