package net.minecraft.client.gui.screens.inventory;

/**
 * Kiln's stand-in for {@code ItemCombinerScreen}: the screen of a menu that combines two items into a third (the anvil's,
 * the smithing table's), its background picture by {@code menuResource}. Written by hand (D-328: BCLib's anvil screen
 * extends it, Stendhal's anvil mixin names its constructor, D-315). The game draws its own such screens.
 */
public abstract class ItemCombinerScreen<T extends net.minecraft.world.inventory.ItemCombinerMenu>
        extends AbstractContainerScreen<T> implements net.minecraft.world.inventory.ContainerListener {
    private final net.minecraft.resources.Identifier menuResource;

    public ItemCombinerScreen(T menu, net.minecraft.world.entity.player.Inventory inventory,
            net.minecraft.network.chat.Component title, net.minecraft.resources.Identifier menuResource) {
        super(menu, inventory, title);
        this.menuResource = menuResource;
    }

    protected ItemCombinerScreen() {
        this.menuResource = null;
    }

    /** What the subclass adds as the screen opens (the anvil's name field). */
    protected void subInit() {}

    @Override
    public void dataChanged(net.minecraft.world.inventory.AbstractContainerMenu menu, int index, int value) {}

    @Override
    public void slotChanged(net.minecraft.world.inventory.AbstractContainerMenu menu, int slot,
            net.minecraft.world.item.ItemStack stack) {}
}
