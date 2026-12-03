package net.minecraft.client.gui.components.tabs;

import com.google.common.collect.ImmutableList;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractContainerWidget;
import net.minecraft.client.gui.components.TabButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.layouts.FrameLayout;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;

/**
 * Kiln's stand-in for {@code TabNavigationBar}: a row of tab buttons over a screen; a click, Ctrl+Tab or the number
 * keys choose a tab through the {@link TabManager}. The buttons share the width, side by side.
 */
public class TabNavigationBar extends AbstractContainerWidget {
    protected final FrameLayout layout = new FrameLayout();
    private final TabManager tabManager;
    protected final ImmutableList<Tab> tabs;
    protected final ImmutableList<TabButton> tabButtons;

    protected TabNavigationBar(int x, int y, int width, int height, TabManager tabManager,
            ImmutableList<TabButton> tabButtons, ImmutableList<Tab> tabs) {
        super(x, y, width, height, Component.empty());
        this.tabManager = tabManager;
        this.tabButtons = tabButtons;
        this.tabs = tabs;
    }

    /** Kiln's own: for the generated stand-ins that extend it. */
    protected TabNavigationBar() {
        this.tabManager = new TabManager();
        this.tabButtons = ImmutableList.of();
        this.tabs = ImmutableList.of();
    }

    protected int contentHeight() {
        return height;
    }

    public static Builder builder(TabManager tabManager, int x, int y, int width, int height) {
        return new Builder(tabManager, x, y, width, height);
    }

    /** The bar is {@code width} wide now: its buttons share it. */
    public void arrangeElements(int width) {
        this.width = width;
        int count = tabButtons.size();
        if (count == 0) {
            return;
        }
        int each = Math.max(1, width / count);
        int at = getX();
        for (TabButton button : tabButtons) {
            button.setWidth(each);
            button.setPosition(at, getY());
            at += each;
        }
    }

    @Override
    public boolean isMouseOver(double mouseX, double mouseY) {
        return tabButtons.stream().anyMatch(b -> b.isMouseOver(mouseX, mouseY));
    }

    @Override
    public List<? extends GuiEventListener> children() {
        return tabButtons;
    }

    public List<Tab> getTabs() {
        return tabs;
    }

    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        for (TabButton button : tabButtons) {
            button.extractRenderState(graphics, mouseX, mouseY, partialTick);
        }
    }

    @Override
    public ScreenRectangle getRectangle() {
        return new ScreenRectangle(getX(), getY(), getWidth(), contentHeight());
    }

    public void selectTab(int index, boolean playSound) {
        if (index >= 0 && index < tabs.size()) {
            tabManager.setCurrentTab(tabs.get(index), playSound);
        }
    }

    public void setTabActiveState(int index, boolean active) {
        if (index >= 0 && index < tabButtons.size()) {
            tabButtons.get(index).active = active;
        }
    }

    public void setTabTooltip(int index, Tooltip tooltip) {
        if (index >= 0 && index < tabButtons.size()) {
            tabButtons.get(index).setTooltip(tooltip);
        }
    }

    private int currentTabIndex() {
        return tabs.indexOf(tabManager.getCurrentTab());
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.hasControlDown() && event.isCycleFocus() && !tabs.isEmpty()) {
            int next = Math.floorMod(currentTabIndex() + (event.hasShiftDown() ? -1 : 1), tabs.size());
            selectTab(next, true);
            return true;
        }
        int number = event.key() - 49;
        if (event.hasControlDown() && number >= 0 && number < 9 && number < tabs.size()) {
            selectTab(number, true);
            return true;
        }
        return false;
    }

    public static class Builder {
        protected final int x;
        protected final int y;
        protected final int width;
        protected final int height;
        protected final TabManager tabManager;
        protected final List<TabButton> tabButtons = new ArrayList<>();
        protected final List<Tab> tabs = new ArrayList<>();

        protected Builder(TabManager tabManager, int x, int y, int width, int height) {
            this.tabManager = tabManager;
            this.x = x;
            this.y = y;
            this.width = width;
            this.height = height;
        }

        public Builder addTab(TabButton button, Tab tab) {
            tabButtons.add(button);
            tabs.add(tab);
            return this;
        }

        public TabNavigationBar build() {
            return new TabNavigationBar(x, y, width, height, tabManager, ImmutableList.copyOf(tabButtons),
                    ImmutableList.copyOf(tabs));
        }
    }
}
