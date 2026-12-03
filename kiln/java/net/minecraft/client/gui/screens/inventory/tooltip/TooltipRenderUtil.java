package net.minecraft.client.gui.screens.inventory.tooltip;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

/**
 * Kiln's stand-in for {@code TooltipRenderUtil}: a tooltip's box around its text area, which
 * {@code GuiGraphicsExtractor.tooltip} draws before the lines. The game draws its two nine-sliced sprites (a tooltip
 * style's, or vanilla's); Kiln draws the dark box with the purple edge in fills (vanilla's look before the sprites, as
 * Horizon draws it), whatever the style. A mod's mixin at its head draws its own instead (Iceberg's gradients, D-304).
 */
public class TooltipRenderUtil {
    public static final Identifier BACKGROUND_SPRITE = Identifier.withDefaultNamespace("tooltip/background");
    public static final Identifier FRAME_SPRITE = Identifier.withDefaultNamespace("tooltip/frame");

    public TooltipRenderUtil() {}

    /** The box around the text area {@code width} by {@code height} from (x, y), in the style {@code style}. */
    public static void extractTooltipBackground(GuiGraphicsExtractor graphics, int x, int y, int width, int height,
            Identifier style) {
        int ops = graphics.kiln$opCount();
        int background = 0xF0100010;
        int top = 0x505000FF;
        int bottom = 0x5028007F;
        graphics.fill(x - 3, y - 4, x + width + 3, y - 3, background);
        graphics.fill(x - 3, y + height + 3, x + width + 3, y + height + 4, background);
        graphics.fill(x - 3, y - 3, x + width + 3, y + height + 3, background);
        graphics.fill(x - 4, y - 3, x - 3, y + height + 3, background);
        graphics.fill(x + width + 3, y - 3, x + width + 4, y + height + 3, background);
        graphics.fillGradient(x - 3, y - 2, x - 2, y + height + 2, top, bottom);
        graphics.fillGradient(x + width + 2, y - 2, x + width + 3, y + height + 2, top, bottom);
        graphics.fill(x - 3, y - 3, x + width + 3, y - 2, top);
        graphics.fill(x - 3, y + height + 2, x + width + 3, y + height + 3, bottom);
        graphics.kiln$plainBox(graphics.kiln$opCount() - ops);
    }

    /** The background sprite of a tooltip style ({@code tooltip/<path>_background}), vanilla's for none. */
    public static Identifier getBackgroundSprite(Identifier style) {
        return style == null ? BACKGROUND_SPRITE : style.withPath(path -> "tooltip/" + path + "_background");
    }

    /** The frame sprite of a tooltip style ({@code tooltip/<path>_frame}), vanilla's for none. */
    public static Identifier getFrameSprite(Identifier style) {
        return style == null ? FRAME_SPRITE : style.withPath(path -> "tooltip/" + path + "_frame");
    }
}
