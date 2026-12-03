package net.minecraft.client.gui.components;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Kiln's stand-in for {@code AbstractStringWidget}: a widget that is only text, which a click goes through. */
public abstract class AbstractStringWidget extends AbstractWidget {
    private final Font font;
    private int color = 0xFFFFFFFF;

    public AbstractStringWidget(int x, int y, int width, int height, Component message, Font font) {
        super(x, y, width, height, message);
        this.font = font;
        this.active = false;
    }

    @Override
    public void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        kiln$drawText(graphics);
    }

    /**
     * Kiln's own: its text, as the widget lays it out. A mod's widget that only has 26.3's {@link #visitLines} (Fzzy
     * Config's) draws its lines through the game's text renderer.
     */
    protected void kiln$drawText(GuiGraphicsExtractor graphics) {
        visitLines(graphics.textRenderer());
    }

    /** Its lines, to a collector, which draws them (26.3's way); Kiln's widgets draw through {@link #kiln$drawText}. */
    public void visitLines(net.minecraft.client.gui.ActiveTextCollector collector) {}

    @Override
    public void onClick(MouseButtonEvent event, boolean doubleClick) {
        if (componentClickHandler != null && getMessage() != null) {
            componentClickHandler.accept(getMessage().getStyle());
        }
    }

    private java.util.function.Consumer<net.minecraft.network.chat.Style> componentClickHandler;

    /** What a click on its text does with the text's style (a click event runs through it). */
    public AbstractStringWidget setComponentClickHandler(
            java.util.function.Consumer<net.minecraft.network.chat.Style> handler) {
        this.componentClickHandler = handler;
        this.active = handler != null;
        return this;
    }

    protected final Font getFont() {
        return font;
    }

    /** Kiln's own: the colour it draws in. */
    protected int kiln$color() {
        return color;
    }

    public AbstractStringWidget setColor(int color) {
        this.color = color;
        return this;
    }
}
