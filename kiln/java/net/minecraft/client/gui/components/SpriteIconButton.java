package net.minecraft.client.gui.components;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/**
 * Kiln's stand-in for {@code SpriteIconButton}: a button with a sprite on it, alone ({@link CenteredIcon}) or beside its
 * text ({@link TextAndIcon}). The sprite is drawn by name through Kiln's sprite op, as the game's widget sprites are.
 */
public abstract class SpriteIconButton extends Button {
    protected final WidgetSprites sprite;
    protected final int spriteWidth;
    protected final int spriteHeight;
    protected final int spriteOffsetX;
    protected final int spriteOffsetY;
    private final boolean switchToLoadingAfterPress;
    private boolean loading;

    protected SpriteIconButton(int width, int height, Component message, int spriteWidth, int spriteHeight,
            int spriteOffsetX, int spriteOffsetY, WidgetSprites sprite, OnPress onPress, Component tooltip,
            CreateNarration narration, boolean switchToLoadingAfterPress) {
        super(0, 0, width, height, message, onPress, narration == null ? DEFAULT_NARRATION : narration);
        this.sprite = sprite;
        this.spriteWidth = spriteWidth;
        this.spriteHeight = spriteHeight;
        this.spriteOffsetX = spriteOffsetX;
        this.spriteOffsetY = spriteOffsetY;
        this.switchToLoadingAfterPress = switchToLoadingAfterPress;
        if (tooltip != null) {
            setTooltip(Tooltip.create(tooltip));
        }
    }

    /** Kiln's own: for the generated stand-ins that extend it. */
    protected SpriteIconButton() {
        this(0, 0, Component.empty(), 0, 0, 0, 0, null, button -> {}, null, null, false);
    }

    public void setLoading(boolean loading) {
        this.loading = loading;
    }

    public void setLoading(boolean loading, Tooltip tooltip) {
        this.loading = loading;
        if (tooltip != null) {
            setTooltip(tooltip);
        }
    }

    @Override
    public boolean isActive() {
        return super.isActive() && !loading;
    }

    @Override
    public void onPress(InputWithModifiers input) {
        super.onPress(input);
        if (switchToLoadingAfterPress) {
            loading = true;
        }
    }

    protected void extractSprite(GuiGraphicsExtractor graphics, int x, int y) {
        Identifier id = sprite == null ? null : sprite.get(isActive(), isHoveredOrFocused());
        if (id != null) {
            graphics.kiln$sprite(id.toString(), x + spriteOffsetX, y + spriteOffsetY, spriteWidth, spriteHeight, 0, 0);
        }
    }

    protected boolean extractLoadingStateIfLoading(GuiGraphicsExtractor graphics) {
        if (!loading) {
            return false;
        }
        graphics.kiln$sprite("icon/loading", getX() + (getWidth() - 9) / 2, getY() + (getHeight() - 9) / 2, 9, 9, 0, 0);
        return true;
    }

    public static Builder builder(Component message, OnPress onPress, boolean iconOnly) {
        return new Builder(message, onPress, iconOnly);
    }

    /** The sprite alone, in the middle of the button. */
    public static class CenteredIcon extends SpriteIconButton {
        protected CenteredIcon(int width, int height, Component message, int spriteWidth, int spriteHeight,
                int spriteOffsetX, int spriteOffsetY, WidgetSprites sprite, OnPress onPress, Component tooltip,
                CreateNarration narration, boolean switchToLoadingAfterPress) {
            super(width, height, message, spriteWidth, spriteHeight, spriteOffsetX, spriteOffsetY, sprite, onPress,
                    tooltip, narration, switchToLoadingAfterPress);
        }

        @Override
        protected void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
            extractDefaultSprite(graphics);
            if (!extractLoadingStateIfLoading(graphics)) {
                extractSprite(graphics, getX() + getWidth() / 2 - spriteWidth / 2,
                        getY() + getHeight() / 2 - spriteHeight / 2);
            }
        }
    }

    /** The sprite at the left, the text after it. */
    public static class TextAndIcon extends SpriteIconButton {
        protected TextAndIcon(int width, int height, Component message, int spriteWidth, int spriteHeight,
                int spriteOffsetX, int spriteOffsetY, WidgetSprites sprite, OnPress onPress, Component tooltip,
                CreateNarration narration, boolean switchToLoadingAfterPress) {
            super(width, height, message, spriteWidth, spriteHeight, spriteOffsetX, spriteOffsetY, sprite, onPress,
                    tooltip, narration, switchToLoadingAfterPress);
        }

        @Override
        protected void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
            extractDefaultSprite(graphics);
            if (!extractLoadingStateIfLoading(graphics)) {
                extractSprite(graphics, getX() + 2, getY() + getHeight() / 2 - spriteHeight / 2);
            }
            kiln$centredLabel(graphics, 2 + spriteWidth + 2, isActive() ? 0xFFFFFFFF : 0xFFA0A0A0);
        }
    }

    public static class Builder {
        private final Component message;
        private final OnPress onPress;
        private final boolean iconOnly;
        private int width = 150;
        private int height = 20;
        private WidgetSprites sprite;
        private int spriteWidth;
        private int spriteHeight;
        private int spriteOffsetX;
        private int spriteOffsetY;
        private Component tooltip;
        private CreateNarration narration;
        private boolean switchToLoadingAfterPress;

        private Builder(Component message, OnPress onPress, boolean iconOnly) {
            this.message = message;
            this.onPress = onPress;
            this.iconOnly = iconOnly;
        }

        public Builder width(int width) {
            this.width = width;
            return this;
        }

        public Builder size(int width, int height) {
            this.width = width;
            this.height = height;
            return this;
        }

        public Builder sprite(Identifier sprite, int width, int height) {
            return sprite(new WidgetSprites(sprite), width, height);
        }

        public Builder sprite(WidgetSprites sprite, int width, int height) {
            this.sprite = sprite;
            this.spriteWidth = width;
            this.spriteHeight = height;
            return this;
        }

        public Builder spriteOffset(int x, int y) {
            this.spriteOffsetX = x;
            this.spriteOffsetY = y;
            return this;
        }

        public Builder tooltip(Component tooltip) {
            this.tooltip = tooltip;
            return this;
        }

        public Builder withTootip() {
            this.tooltip = message;
            return this;
        }

        public Builder narration(CreateNarration narration) {
            this.narration = narration;
            return this;
        }

        public Builder switchToLoadingAfterPress() {
            this.switchToLoadingAfterPress = true;
            return this;
        }

        public SpriteIconButton build() {
            return iconOnly
                    ? new CenteredIcon(width, height, message, spriteWidth, spriteHeight, spriteOffsetX,
                            spriteOffsetY, sprite, onPress, tooltip, narration, switchToLoadingAfterPress)
                    : new TextAndIcon(width, height, message, spriteWidth, spriteHeight, spriteOffsetX,
                            spriteOffsetY, sprite, onPress, tooltip, narration, switchToLoadingAfterPress);
        }
    }
}
