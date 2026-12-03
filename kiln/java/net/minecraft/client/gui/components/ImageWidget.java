package net.minecraft.client.gui.components;

import net.minecraft.client.gui.ComponentPath;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.FocusNavigationEvent;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/**
 * Kiln's stand-in for {@code ImageWidget}: a picture in a widget's box, a texture or a sprite by name; it takes no
 * click, no focus and plays no sound. Kiln draws a sprite; a texture of a mod's own is a box of its size.
 */
public abstract class ImageWidget extends AbstractWidget {
    private ImageWidget(int x, int y, int width, int height) {
        super(x, y, width, height, Component.empty());
    }

    public static ImageWidget texture(int width, int height, Identifier texture, int textureWidth, int textureHeight) {
        return new Texture(width, height, texture);
    }

    public static ImageWidget sprite(int width, int height, Identifier sprite) {
        return new Sprite(width, height, sprite);
    }

    @Override
    public void playDownSound(SoundManager sounds) {}

    @Override
    public boolean isActive() {
        return false;
    }

    public abstract void updateResource(Identifier resource);

    public ComponentPath nextFocusPath(FocusNavigationEvent event) {
        return null;
    }

    private static final class Sprite extends ImageWidget {
        private Identifier sprite;

        Sprite(int width, int height, Identifier sprite) {
            super(0, 0, width, height);
            this.sprite = sprite;
        }

        @Override
        public void updateResource(Identifier resource) {
            this.sprite = resource;
        }

        @Override
        protected void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY,
                float partialTick) {
            graphics.kiln$sprite(sprite.toString(), getX(), getY(), getWidth(), getHeight(), 0, 0);
        }
    }

    private static final class Texture extends ImageWidget {
        private Identifier texture;

        Texture(int width, int height, Identifier texture) {
            super(0, 0, width, height);
            this.texture = texture;
        }

        @Override
        public void updateResource(Identifier resource) {
            this.texture = resource;
        }

        @Override
        protected void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY,
                float partialTick) {
            graphics.kiln$sprite(texture.toString(), getX(), getY(), getWidth(), getHeight(), 0, 0);
        }
    }
}
