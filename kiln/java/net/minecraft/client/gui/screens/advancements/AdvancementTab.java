// Kiln's stand-in (D-352): one tree's tab of the advancements screen, as vanilla's is shaped: its root, its widgets by
// advancement, its place among the tabs. A mod's tab (Paginated Advancements') extends it and draws itself.

package net.minecraft.client.gui.screens.advancements;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementNode;
import net.minecraft.advancements.DisplayInfo;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;

public class AdvancementTab {
    private final Minecraft minecraft;
    private final AdvancementsScreen screen;
    private final AdvancementTabType type;
    private final int index;
    private final AdvancementNode rootNode;
    private final ItemStack icon;
    private final Component title;
    private final Identifier background;
    private final AdvancementWidget root;
    private final Map<AdvancementHolder, AdvancementWidget> widgets = new LinkedHashMap<>();

    public AdvancementTab(Minecraft minecraft, AdvancementsScreen screen, AdvancementTabType type, int index,
            AdvancementWidget root, ItemStackTemplate icon, Component title, Identifier background) {
        this.minecraft = minecraft;
        this.screen = screen;
        this.type = type;
        this.index = index;
        this.root = root;
        this.rootNode = root != null ? kiln$node(root) : null;
        this.icon = icon != null ? icon.create() : ItemStack.EMPTY;
        this.title = title;
        this.background = background;
        if (root != null && rootNode != null) {
            widgets.put(rootNode.holder(), root);
        }
    }

    protected AdvancementTab() {
        this(Minecraft.getInstance(), null, AdvancementTabType.ABOVE, 0, null, null, Component.empty(), null);
    }

    /** The node a widget shows (its field, as vanilla's). */
    private static AdvancementNode kiln$node(AdvancementWidget widget) {
        try {
            java.lang.reflect.Field field = AdvancementWidget.class.getDeclaredField("advancementNode");
            field.setAccessible(true);
            return (AdvancementNode) field.get(widget);
        } catch (ReflectiveOperationException e) {
            return null;
        }
    }

    public AdvancementTabType getType() {
        return type;
    }

    public int getIndex() {
        return index;
    }

    public AdvancementNode getRootNode() {
        return rootNode;
    }

    public AdvancementHolder getRootAdvancement() {
        return rootNode != null ? rootNode.holder() : null;
    }

    public Component getTitle() {
        return title;
    }

    public DisplayInfo getDisplay() {
        return rootNode != null && rootNode.advancement() != null && rootNode.advancement().display() != null
                ? rootNode.advancement().display().orElse(null) : null;
    }

    /** Adds the widget of {@code node}, when it has a display, and joins it to its parent's. */
    public void addAdvancement(AdvancementNode node) {
        AdvancementWidget widget = AdvancementWidget.createWidget(minecraft, node);
        if (widget != null) {
            widgets.put(node.holder(), widget);
            widget.attachToParent(this);
        }
    }

    public AdvancementWidget getWidget(AdvancementHolder holder) {
        return widgets.get(holder);
    }

    public AdvancementsScreen getScreen() {
        return screen;
    }
}
