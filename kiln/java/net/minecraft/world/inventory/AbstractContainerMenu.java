package net.minecraft.world.inventory;

import net.minecraft.core.NonNullList;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Kiln's stand-in for {@code AbstractContainerMenu}: what a player has open, its slots in order as the mod's code adds
 * them. On Kiln's server side a menu is built only to learn its slots' places ({@code Player.openMenu}): the game opens
 * the window and moves the items.
 */
public abstract class AbstractContainerMenu {
    public final NonNullList<Slot> slots = NonNullList.create();
    public final int containerId;
    private final MenuType<?> menuType;
    private ItemStack carried = ItemStack.EMPTY;

    protected AbstractContainerMenu(MenuType<?> menuType, int containerId) {
        this.menuType = menuType;
        this.containerId = containerId;
    }

    public MenuType<?> getType() {
        if (menuType == null) {
            throw new UnsupportedOperationException("a menu made without a type");
        }
        return menuType;
    }

    protected Slot addSlot(Slot slot) {
        slot.index = slots.size();
        slots.add(slot);
        return slot;
    }

    /**
     * Kiln's own: the player's main inventory (27 slots in three rows) at {@code x, y} and the hotbar 58 pixels below,
     * as the game's menus add them after their own slots.
     */
    protected void kiln$inventory(net.minecraft.world.entity.player.Inventory inventory, int x, int y) {
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new Slot(inventory, column + row * 9 + 9, x + column * 18, y + row * 18));
            }
        }
        for (int column = 0; column < 9; column++) {
            addSlot(new Slot(inventory, column, x + column * 18, y + 58));
        }
    }

    public Slot getSlot(int index) {
        return slots.get(index);
    }

    public abstract ItemStack quickMoveStack(Player player, int index);

    public abstract boolean stillValid(Player player);

    public void broadcastChanges() {}

    public void slotsChanged(Container container) {
        broadcastChanges();
    }

    public void removed(Player player) {}

    public boolean clickMenuButton(Player player, int id) {
        return false;
    }

    /** Each slot's stack, in the slots' order, as a new list (vanilla's; Smooth Swapping compares two of them, D-360). */
    public net.minecraft.core.NonNullList<ItemStack> getItems() {
        net.minecraft.core.NonNullList<ItemStack> items = net.minecraft.core.NonNullList.create();
        for (Slot slot : slots) {
            items.add(slot.getItem());
        }
        return items;
    }

    public ItemStack getCarried() {
        return carried;
    }

    public void setCarried(ItemStack stack) {
        carried = stack;
    }

    /** A comparator's signal from a container: none when it is empty, else 1 and up to 14 more as it fills. */
    public static int getRedstoneSignalFromContainer(Container container) {
        if (container == null || container.getContainerSize() == 0) {
            return 0;
        }
        float full = 0;
        boolean any = false;
        for (int i = 0; i < container.getContainerSize(); i++) {
            ItemStack stack = container.getItem(i);
            if (!stack.isEmpty()) {
                any = true;
                full += (float) stack.getCount() / container.getMaxStackSize(stack);
            }
        }
        return any ? 1 + (int) (full / container.getContainerSize() * 14) : 0;
    }

    /**
     * Moves {@code stack} into the slots from {@code start} to {@code end} (excluded), backwards if asked: first onto
     * stacks of the same item, then into empty slots that take it. Whether any of it moved.
     */
    protected boolean moveItemStackTo(ItemStack stack, int start, int end, boolean backwards) {
        boolean moved = false;
        for (int pass = 0; pass < 2 && !stack.isEmpty(); pass++) {
            for (int k = 0; k < end - start && !stack.isEmpty(); k++) {
                Slot slot = slots.get(backwards ? end - 1 - k : start + k);
                ItemStack there = slot.getItem();
                int max = slot.getMaxStackSize(stack);
                if (pass == 0 && !there.isEmpty() && ItemStack.isSameItemSameComponents(stack, there)
                        && there.getCount() < max) {
                    int n = Math.min(stack.getCount(), max - there.getCount());
                    there.grow(n);
                    stack.shrink(n);
                    slot.setChanged();
                    moved = true;
                } else if (pass == 1 && there.isEmpty() && slot.mayPlace(stack)) {
                    slot.setByPlayer(stack.split(Math.min(stack.getCount(), max)));
                    moved = true;
                }
            }
        }
        return moved;
    }
    /**
     * Vanilla's click on a slot ({@code slotId}, -999 outside the menu), as the window's client predicts it before the
     * game hears of it (D-306): a pick up or a put down with either button. Kiln's mirror of the menu then shows what
     * the click did at once (Mouse Tweaks' wheel reads the carried stack and the slots after each of its clicks); the
     * game's own answer comes with the next tick and replaces it. Quick moves, drags, swaps, throws, clones and a
     * double click's gathering wait for that answer.
     */
    public void clicked(int slotId, int button, ContainerInput input, Player player) {
        try {
            doClick(slotId, button, input, player);
        } catch (RuntimeException e) {
            kiln.Native.log("Kiln: a click on slot " + slotId + " of " + getClass().getName() + " wasn't predicted: " + e);
        }
    }

    private void doClick(int slotId, int button, ContainerInput input, Player player) {
        if (input != ContainerInput.PICKUP || button != 0 && button != 1) {
            return;
        }
        boolean primary = button == 0;
        ItemStack carried = getCarried();
        if (slotId == -999) {
            // Thrown out of the window: the game drops it.
            if (!carried.isEmpty()) {
                if (primary) {
                    setCarried(ItemStack.EMPTY);
                } else {
                    carried.shrink(1);
                }
            }
            return;
        }
        if (slotId < 0 || slotId >= slots.size()) {
            return;
        }
        Slot slot = slots.get(slotId);
        ItemStack here = slot.getItem();
        if (here.isEmpty()) {
            if (!carried.isEmpty()) {
                setCarried(slot.safeInsert(carried, primary ? carried.getCount() : 1));
            }
        } else if (slot.mayPickup(player)) {
            if (carried.isEmpty()) {
                ItemStack taken = slot.safeTake(primary ? here.getCount() : (here.getCount() + 1) / 2,
                        Integer.MAX_VALUE, player);
                if (!taken.isEmpty()) {
                    setCarried(taken);
                }
            } else if (slot.mayPlace(carried)) {
                if (ItemStack.isSameItemSameComponents(here, carried)) {
                    setCarried(slot.safeInsert(carried, primary ? carried.getCount() : 1));
                } else if (carried.getCount() <= slot.getMaxStackSize(carried)) {
                    setCarried(here);
                    slot.setByPlayer(carried);
                }
            } else if (ItemStack.isSameItemSameComponents(here, carried)) {
                ItemStack taken = slot.safeTake(here.getCount(), carried.getMaxStackSize() - carried.getCount(), player);
                carried.grow(taken.getCount());
            }
        }
        slot.setChanged();
    }
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    public java.util.List<net.minecraft.world.inventory.ContainerListener> containerListeners;
    public void addSlotListener(net.minecraft.world.inventory.ContainerListener p0) { kiln.Missing.called("net.minecraft.world.inventory.AbstractContainerMenu.addSlotListener"); }
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    public net.minecraft.core.NonNullList<net.minecraft.world.item.ItemStack> lastSlots;
    public net.minecraft.core.NonNullList<net.minecraft.world.inventory.RemoteSlot> remoteSlots;
    private boolean suppressRemoteUpdates;
    public void addInventoryHotbarSlots(net.minecraft.world.Container p0, int p1, int p2) { kiln.Missing.called("net.minecraft.world.inventory.AbstractContainerMenu.addInventoryHotbarSlots"); }
    public void addInventoryExtendedSlots(net.minecraft.world.Container p0, int p1, int p2) { kiln.Missing.called("net.minecraft.world.inventory.AbstractContainerMenu.addInventoryExtendedSlots"); }
    public void addStandardInventorySlots(net.minecraft.world.Container p0, int p1, int p2) { kiln.Missing.called("net.minecraft.world.inventory.AbstractContainerMenu.addStandardInventorySlots"); }
    public boolean isValidSlotIndex(int p0) { kiln.Missing.called("net.minecraft.world.inventory.AbstractContainerMenu.isValidSlotIndex"); return false; }
    public void sendAllDataToRemote() { kiln.Missing.called("net.minecraft.world.inventory.AbstractContainerMenu.sendAllDataToRemote"); }
    public boolean canTakeItemForPickAll(net.minecraft.world.item.ItemStack p0, net.minecraft.world.inventory.Slot p1) { kiln.Missing.called("net.minecraft.world.inventory.AbstractContainerMenu.canTakeItemForPickAll"); return false; }
    public void setItem(int p0, int p1, net.minecraft.world.item.ItemStack p2) { kiln.Missing.called("net.minecraft.world.inventory.AbstractContainerMenu.setItem"); }
    public void setData(int p0, int p1) { kiln.Missing.called("net.minecraft.world.inventory.AbstractContainerMenu.setData"); }
    public static int getQuickcraftType(int p0) { kiln.Missing.called("net.minecraft.world.inventory.AbstractContainerMenu.getQuickcraftType"); return 0; }
    public static int getQuickcraftHeader(int p0) { kiln.Missing.called("net.minecraft.world.inventory.AbstractContainerMenu.getQuickcraftHeader"); return 0; }
    public static int getQuickcraftMask(int p0, int p1) { kiln.Missing.called("net.minecraft.world.inventory.AbstractContainerMenu.getQuickcraftMask"); return 0; }
    public static boolean canItemQuickReplace(net.minecraft.world.inventory.Slot p0, net.minecraft.world.item.ItemStack p1, boolean p2) { kiln.Missing.called("net.minecraft.world.inventory.AbstractContainerMenu.canItemQuickReplace"); return false; }
    public static int getQuickCraftPlaceCount(int p0, int p1, net.minecraft.world.item.ItemStack p2) { kiln.Missing.called("net.minecraft.world.inventory.AbstractContainerMenu.getQuickCraftPlaceCount"); return 0; }
    public boolean canDragTo(net.minecraft.world.inventory.Slot p0) { kiln.Missing.called("net.minecraft.world.inventory.AbstractContainerMenu.canDragTo"); return false; }
    public static int getRedstoneSignalFromBlockEntity(net.minecraft.world.level.block.entity.BlockEntity p0) { kiln.Missing.called("net.minecraft.world.inventory.AbstractContainerMenu.getRedstoneSignalFromBlockEntity"); return 0; }
    public int getStateId() { kiln.Missing.called("net.minecraft.world.inventory.AbstractContainerMenu.getStateId"); return 0; }
    public int incrementStateId() { kiln.Missing.called("net.minecraft.world.inventory.AbstractContainerMenu.incrementStateId"); return 0; }
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    protected static boolean stillValid(net.minecraft.world.inventory.ContainerLevelAccess p0, net.minecraft.world.entity.player.Player p1, net.minecraft.world.level.block.Block p2) { kiln.Missing.called("net.minecraft.world.inventory.AbstractContainerMenu.stillValid"); return false; }
    protected static void checkContainerSize(net.minecraft.world.Container p0, int p1) { kiln.Missing.called("net.minecraft.world.inventory.AbstractContainerMenu.checkContainerSize"); }
    protected static void checkContainerDataCount(net.minecraft.world.inventory.ContainerData p0, int p1) { kiln.Missing.called("net.minecraft.world.inventory.AbstractContainerMenu.checkContainerDataCount"); }
    protected net.minecraft.world.inventory.DataSlot addDataSlot(net.minecraft.world.inventory.DataSlot p0) { kiln.Missing.called("net.minecraft.world.inventory.AbstractContainerMenu.addDataSlot"); return null; }
    protected void addDataSlots(net.minecraft.world.inventory.ContainerData p0) { kiln.Missing.called("net.minecraft.world.inventory.AbstractContainerMenu.addDataSlots"); }
    public void setSynchronizer(net.minecraft.world.inventory.ContainerSynchronizer p0) { kiln.Missing.called("net.minecraft.world.inventory.AbstractContainerMenu.setSynchronizer"); }
    public void removeSlotListener(net.minecraft.world.inventory.ContainerListener p0) { kiln.Missing.called("net.minecraft.world.inventory.AbstractContainerMenu.removeSlotListener"); }
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    protected void clearContainer(net.minecraft.world.entity.player.Player p0, net.minecraft.world.Container p1) { kiln.Missing.called("net.minecraft.world.inventory.AbstractContainerMenu.clearContainer"); }
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    public void broadcastFullState() { kiln.Missing.called("net.minecraft.world.inventory.AbstractContainerMenu.broadcastFullState"); }
    // End of what tools/kiln-stubs.py generated.
}
