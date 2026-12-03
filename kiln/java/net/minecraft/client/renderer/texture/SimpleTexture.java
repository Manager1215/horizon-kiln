package net.minecraft.client.renderer.texture;

import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;

/**
 * Kiln's stand-in for {@code SimpleTexture}: a texture from a resource, by its id ({@code minecraft:textures/...}). It
 * is a {@link ReloadableTexture}, as the game's is (D-264): a mod's texture that extends it goes where the game takes a
 * {@code ReloadableTexture} (Nuit's skyboxes, AzureLib's animated textures), and the JVM's verifier checks that parent.
 */
public class SimpleTexture extends ReloadableTexture {
    public SimpleTexture(Identifier location) {
        super(location);
    }

    /** The game reads the image from the resources here; Kiln reads none (the game draws its own textures). */
    @Override
    public TextureContents loadContents(ResourceManager resources) {
        kiln.Missing.called("net.minecraft.client.renderer.texture.SimpleTexture.loadContents");
        return new TextureContents((com.mojang.blaze3d.platform.NativeImage) null,
                (net.minecraft.client.resources.metadata.texture.TextureMetadataSection) null);
    }

    /** Kiln's own: the resource it is from. */
    public Identifier kiln$location() {
        return resourceId();
    }
}
