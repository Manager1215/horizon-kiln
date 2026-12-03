package net.minecraft.client.gui.components;

import net.minecraft.client.gui.components.tabs.Tab;
import net.minecraft.client.gui.components.tabs.TabManager;
import net.minecraft.client.input.MouseButtonEvent;

/** Kiln's stand-in for {@code TabButton}: the button of one tab; pressing it makes that tab the manager's current. */
public abstract class TabButton extends AbstractWidget.WithInactiveMessage {
    private final TabManager tabManager;
    private final Tab tab;

    public TabButton(TabManager tabManager, Tab tab, int width, int height) {
        super(0, 0, width, height, tab.getTabTitle());
        this.tabManager = tabManager;
        this.tab = tab;
    }

    /** Kiln's own: for the generated stand-ins that extend it. */
    protected TabButton() {
        this.tabManager = null;
        this.tab = null;
    }

    @Override
    public void onClick(MouseButtonEvent event, boolean doubleClick) {
        if (tabManager != null) {
            tabManager.setCurrentTab(tab, true);
        }
    }

    public Tab tab() {
        return tab;
    }

    public boolean isSelected() {
        return tabManager != null && tab.equals(tabManager.getCurrentTab());
    }
}
