package net.minecraft.client.gui.components.tabs;

import java.util.function.Consumer;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.layouts.FrameLayout;
import net.minecraft.client.gui.layouts.GridLayout;
import net.minecraft.client.gui.layouts.Layout;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.network.chat.Component;

/** Kiln's stand-in for {@code GridLayoutTab}: a tab whose widgets sit in a grid, laid out at the top of the tab area. */
public class GridLayoutTab implements Tab {
    private final Component title;
    protected final GridLayout layout = new GridLayout();

    public GridLayoutTab(Component title) {
        this.title = title;
    }

    /** Kiln's own: for the generated stand-ins that extend it. */
    protected GridLayoutTab() {
        this(Component.empty());
    }

    @Override
    public Component getTabTitle() {
        return title;
    }

    @Override
    public Component getTabExtraNarration() {
        return Component.empty();
    }

    @Override
    public void visitChildren(Consumer<AbstractWidget> visitor) {
        layout.visitWidgets(visitor);
    }

    @Override
    public void doLayout(ScreenRectangle area) {
        layout.arrangeElements();
        FrameLayout.alignInRectangle(layout, area, 0.5F, 0.16666667F);
    }

    @Override
    public Layout getLayout() {
        return layout;
    }
}
