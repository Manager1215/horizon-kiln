package net.minecraft.world.level.block.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Kiln's stand-in for the game's {@code ShulkerBoxBlockEntity}: its 27 slots, as the game's. A mod makes one to read a
 * shulker box item's contents into (ShulkerBoxTooltip's preview sizes its inventory by {@link #getContainerSize()},
 * which the generated stand-in answered 0: the preview said "Empty", D-319). The box in the world is Horizon's; its
 * lid's opening is drawn by Horizon, so {@link #getProgress} is closed.
 */
public class ShulkerBoxBlockEntity extends RandomizableContainerBlockEntity implements net.minecraft.world.WorldlyContainer {
    public static final int CONTAINER_SIZE = 27;
    private static final int[] SLOTS = java.util.stream.IntStream.range(0, CONTAINER_SIZE).toArray();

    private NonNullList<ItemStack> itemStacks = NonNullList.withSize(CONTAINER_SIZE, ItemStack.EMPTY);

    public ShulkerBoxBlockEntity(DyeColor color, BlockPos pos, BlockState state) {
        super((BlockEntityType<?>) null, pos, state);
    }

    public ShulkerBoxBlockEntity(BlockPos pos, BlockState state) {
        super((BlockEntityType<?>) null, pos, state);
    }

    protected ShulkerBoxBlockEntity() {
        super();
    }

    @Override
    public int getContainerSize() {
        return itemStacks.size();
    }

    @Override
    protected NonNullList<ItemStack> getItems() {
        return itemStacks;
    }

    @Override
    protected void setItems(NonNullList<ItemStack> items) {
        itemStacks = items;
    }

    @Override
    protected Component getDefaultName() {
        return Component.translatable("container.shulkerBox");
    }

    @Override
    public int[] getSlotsForFace(Direction side) {
        return SLOTS.clone();
    }

    /** As the game's: anything but another shulker box (by its id, Kiln's items have no block of their own here). */
    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, Direction side) {
        return !String.valueOf(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem())).endsWith("shulker_box");
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return true;
    }

    /** How far the lid is open: closed (Horizon draws the box's own). */
    public float getProgress(float partialTick) {
        return 0.0F;
    }

    public static enum AnimationStatus {
        CLOSED, OPENING, OPENED, CLOSING;
    }
}
