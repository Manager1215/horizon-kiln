package net.minecraft.client.gui.components.tabs;

import com.google.common.collect.ImmutableList;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.TabButton;

/**
 * Kiln's stand-in for {@code MenuTabBar}: 26.3's tab bar of the menus (options, world creation): the tabs in a row of
 * labels, the chosen one underlined, centred under the title.
 */
public class MenuTabBar extends TabNavigationBar {
    public static final int HEIGHT = 24;
    public static final int MAX_WIDTH = 400;
    public static final int MARGIN = 14;

    public MenuTabBar(int x, int y, int width, int height, TabManager tabManager,
            ImmutableList<TabButton> tabButtons, ImmutableList<Tab> tabs) {
        super(x, y, width, height, tabManager, tabButtons, tabs);
    }

    /** Kiln's own: for the generated stand-ins that extend it. */
    protected MenuTabBar() {
        super();
    }

    public static Builder builder(TabManager tabManager, int width) {
        return new Builder(tabManager, width);
    }

    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractWidgetRenderState(graphics, mouseX, mouseY, partialTick);
    }

    /** The bar is {@code width} wide: at most {@link #MAX_WIDTH}, centred in it, its buttons sharing that. */
    @Override
    public void arrangeElements(int width) {
        int barWidth = Math.min(MAX_WIDTH, width) - 2 * MARGIN;
        super.arrangeElements(Math.max(barWidth, 1));
        int shift = (width - this.width) / 2 - getX();
        for (TabButton button : tabButtons) {
            button.setX(button.getX() + shift);
        }
        setX(getX() + shift);
    }

    public static class MenuTabButton extends TabButton {
        public MenuTabButton(TabManager tabManager, Tab tab, int width, int height) {
            super(tabManager, tab, width, height);
        }

        /** Kiln's own: for the generated stand-ins that extend it. */
        protected MenuTabButton() {
            super();
        }

        @Override
        protected void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY,
                float partialTick) {
            renderMenuBackground(graphics, getX(), getY(), getRight(), getBottom());
            kiln$centredLabel(graphics, 4, isSelected() || isHoveredOrFocused() ? 0xFFFFFFFF : 0xFFA0A0A0);
            if (isSelected()) {
                graphics.fill(getX() + 4, getBottom() - 4, getRight() - 4, getBottom() - 2, 0xFFFFFFFF);
            }
        }

        protected void renderMenuBackground(GuiGraphicsExtractor graphics, int x1, int y1, int x2, int y2) {}
    }

    public static class Builder extends TabNavigationBar.Builder {
        private Builder(TabManager tabManager, int width) {
            super(tabManager, 0, 0, width, HEIGHT);
        }

        public Builder addTab(Tab tab) {
            addTab(new MenuTabButton(tabManager, tab, 0, HEIGHT), tab);
            return this;
        }

        public Builder addTabs(Tab... tabs) {
            for (Tab tab : tabs) {
                addTab(tab);
            }
            return this;
        }

        @Override
        public MenuTabBar build() {
            MenuTabBar bar = new MenuTabBar(x, y, width, height, tabManager, ImmutableList.copyOf(tabButtons),
                    ImmutableList.copyOf(tabs));
            bar.arrangeElements(width);
            return bar;
        }
    }
}
