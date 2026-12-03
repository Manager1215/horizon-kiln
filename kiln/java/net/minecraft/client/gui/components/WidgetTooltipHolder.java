package net.minecraft.client.gui.components;

/**
 * Kiln's stand-in for {@code WidgetTooltipHolder}: a widget's tooltip and its delay, as the game keeps them in
 * {@code AbstractWidget.tooltip} (mods read that field: FPS Reducer, Enchanting Infuser). Kiln draws the tooltip
 * at once while the widget is hovered ({@link AbstractWidget}); the delay is kept, not waited for.
 */
public class WidgetTooltipHolder {
    public java.time.Duration delay = java.time.Duration.ZERO;
    public long displayStartTime;
    public boolean wasDisplayed;
    private Tooltip tooltip;

    public WidgetTooltipHolder() {
    }

    public void setDelay(java.time.Duration delay) {
        this.delay = delay;
    }

    public void set(Tooltip tooltip) {
        this.tooltip = tooltip;
    }

    public Tooltip get() {
        return tooltip;
    }

    /** The game's step that shows the tooltip once its delay is over: Kiln's shows it while hovered. */
    public void refreshTooltipForNextRenderPass(net.minecraft.client.gui.GuiGraphicsExtractor graphics, int mouseX,
            int mouseY, boolean hovered, boolean focused, net.minecraft.client.gui.navigation.ScreenRectangle area) {
        if (tooltip != null && (hovered || focused)) {
            wasDisplayed = true;
            graphics.kiln$tooltip(tooltip.kiln$message(), mouseX, mouseY);
        } else {
            wasDisplayed = false;
        }
    }

    public net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipPositioner createTooltipPositioner(
            net.minecraft.client.gui.navigation.ScreenRectangle area, boolean hovered, boolean focused) {
        kiln.Missing.called("net.minecraft.client.gui.components.WidgetTooltipHolder.createTooltipPositioner");
        return null;
    }
}
