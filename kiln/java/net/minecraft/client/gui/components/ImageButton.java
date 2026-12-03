package net.minecraft.client.gui.components;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

/**
 * Kiln's stand-in for {@code ImageButton}: a button drawn as one of its sprites, by the game's sprite names. Its
 * sprites are kept, as vanilla's, since mods tell buttons apart by them (Not Enough Recipe Book finds the recipe
 * book's button so, D-306).
 */
public class ImageButton extends Button {
    public WidgetSprites sprites;

    public ImageButton(int x, int y, int width, int height, WidgetSprites sprites, Button.OnPress onPress) {
        this(x, y, width, height, sprites, onPress, Component.empty());
    }

    public ImageButton(int width, int height, WidgetSprites sprites, Button.OnPress onPress, Component message) {
        this(0, 0, width, height, sprites, onPress, message);
    }

    public ImageButton(int x, int y, int width, int height, WidgetSprites sprites, Button.OnPress onPress,
            Component message) {
        super(x, y, width, height, message, onPress, DEFAULT_NARRATION);
        this.sprites = sprites;
    }

    @Override
    public void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        if (sprites != null) {
            graphics.blitSprite(null, sprites.get(isActive(), isHoveredOrFocused()), getX(), getY(), width, height);
        }
    }

    protected ImageButton() {
        super();
    }
}
