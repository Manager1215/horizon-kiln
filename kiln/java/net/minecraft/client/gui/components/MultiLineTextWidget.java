package net.minecraft.client.gui.components;

import java.util.OptionalInt;
import net.minecraft.client.gui.ActiveTextCollector;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.TextAlignment;
import net.minecraft.network.chat.Component;

/**
 * Kiln's stand-in for {@code MultiLineTextWidget}: text wrapped to a maximum width and row count, from its corner or
 * centred; it is as wide as its widest line and as high as its lines.
 */
public class MultiLineTextWidget extends AbstractStringWidget {
    private OptionalInt maxWidth = OptionalInt.empty();
    private OptionalInt maxRows = OptionalInt.empty();
    private boolean centered;

    public MultiLineTextWidget(Component message, Font font) {
        this(0, 0, message, font);
    }

    public MultiLineTextWidget(int x, int y, Component message, Font font) {
        super(x, y, 0, 0, message, font);
        active = false;
    }

    /** Kiln's own: for the generated stand-ins that extend it. */
    protected MultiLineTextWidget() {
        this(0, 0, Component.empty(), net.minecraft.client.Minecraft.getInstance().font);
    }

    public MultiLineTextWidget setMaxWidth(int maxWidth) {
        this.maxWidth = OptionalInt.of(maxWidth);
        return this;
    }

    public MultiLineTextWidget setMaxRows(int maxRows) {
        this.maxRows = OptionalInt.of(maxRows);
        return this;
    }

    public MultiLineTextWidget setCentered(boolean centered) {
        this.centered = centered;
        return this;
    }

    private MultiLineLabel label() {
        return MultiLineLabel.create(getFont(), maxWidth.orElse(Integer.MAX_VALUE), maxRows.orElse(Integer.MAX_VALUE),
                getMessage() == null ? Component.empty() : getMessage());
    }

    @Override
    public int getWidth() {
        return maxWidth.isPresent() ? Math.min(maxWidth.getAsInt(), label().getWidth()) : label().getWidth();
    }

    @Override
    public int getHeight() {
        return label().getLineCount() * getFont().lineHeight;
    }

    @Override
    public void visitLines(ActiveTextCollector collector) {
        label().visitLines(centered ? TextAlignment.CENTER : TextAlignment.LEFT, getTextX(), getTextY(),
                getFont().lineHeight, collector);
    }

    protected int getTextX() {
        return centered ? getX() + getWidth() / 2 : getX();
    }

    protected int getTextY() {
        return getY();
    }

    @Override
    protected void kiln$drawText(GuiGraphicsExtractor graphics) {
        visitLines(graphics.textRenderer());
    }
}
