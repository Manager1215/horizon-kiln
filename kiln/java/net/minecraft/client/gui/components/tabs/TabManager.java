package net.minecraft.client.gui.components.tabs;

import java.util.Objects;
import java.util.function.Consumer;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.navigation.ScreenRectangle;

/**
 * Kiln's stand-in for {@code TabManager}: the tab shown on a screen. Choosing one takes the old tab's widgets off the
 * screen, puts the new one's on and lays it out in the tab area (vanilla's, with no sound: Kiln's click plays its own).
 */
public class TabManager {
    private final Consumer<AbstractWidget> addWidget;
    private final Consumer<AbstractWidget> removeWidget;
    private final Consumer<Tab> onSelected;
    private final Consumer<Tab> onDeselected;
    private Tab currentTab;
    private ScreenRectangle tabArea;

    public TabManager(Consumer<AbstractWidget> addWidget, Consumer<AbstractWidget> removeWidget) {
        this(addWidget, removeWidget, tab -> {}, tab -> {});
    }

    public TabManager(Consumer<AbstractWidget> addWidget, Consumer<AbstractWidget> removeWidget,
            Consumer<Tab> onSelected, Consumer<Tab> onDeselected) {
        this.addWidget = addWidget;
        this.removeWidget = removeWidget;
        this.onSelected = onSelected;
        this.onDeselected = onDeselected;
    }

    /** Kiln's own: for the generated stand-ins that extend it. */
    protected TabManager() {
        this(w -> {}, w -> {});
    }

    public void setTabArea(ScreenRectangle area) {
        tabArea = area;
        Tab tab = getCurrentTab();
        if (tab != null) {
            tab.doLayout(area);
        }
    }

    public void setCurrentTab(Tab tab, boolean playSound) {
        setCurrentTab(tab, playSound, true);
    }

    public void setCurrentTab(Tab tab, boolean playSound, boolean narrate) {
        if (Objects.equals(currentTab, tab)) {
            return;
        }
        if (currentTab != null) {
            currentTab.visitChildren(removeWidget);
        }
        Tab old = currentTab;
        currentTab = tab;
        tab.visitChildren(addWidget);
        if (tabArea != null) {
            tab.doLayout(tabArea);
        }
        if (playSound) {
            net.minecraft.client.gui.components.AbstractWidget.playButtonClickSound(
                    net.minecraft.client.Minecraft.getInstance().getSoundManager());
        }
        if (old != null) {
            onDeselected.accept(old);
        }
        onSelected.accept(tab);
    }

    public Tab getCurrentTab() {
        return currentTab;
    }
}
