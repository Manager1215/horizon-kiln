package net.minecraft.world.level.block.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.storage.loot.LootTable;

/**
 * Kiln's stand-in for {@code RandomizableContainerBlockEntity}: a container that may still hold a loot table to fill
 * it, the base of the game's chests and barrels and of many mods' storage blocks. Its slots and menu are
 * {@link BaseContainerBlockEntity}'s, over the subclass's {@code getItems()} (the generated stand-in answered null
 * and false for every slot, so a mod's chest or the ShulkerBoxTooltip preview read nothing, D-319; its menu, D-326).
 * The loot table is kept as set; filling from it is the game's own (Horizon fills its chests natively), so a mod's
 * container is never filled from one here.
 */
public abstract class RandomizableContainerBlockEntity extends BaseContainerBlockEntity implements RandomizableContainer {
    public ResourceKey<LootTable> lootTable;
    public long lootTableSeed;

    protected RandomizableContainerBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    /** Kiln's own: for the generated stand-ins that extend it (kiln/java-gen). */
    protected RandomizableContainerBlockEntity() {
        super();
    }

    @Override
    public ResourceKey<LootTable> getLootTable() {
        return lootTable;
    }

    @Override
    public void setLootTable(ResourceKey<LootTable> lootTable) {
        this.lootTable = lootTable;
    }

    @Override
    public long getLootTableSeed() {
        return lootTableSeed;
    }

    @Override
    public void setLootTableSeed(long seed) {
        this.lootTableSeed = seed;
    }

    @Override
    public boolean isEmpty() {
        return super.isEmpty();
    }

    @Override
    public ItemStack getItem(int slot) {
        return super.getItem(slot);
    }

    @Override
    public ItemStack removeItem(int slot, int count) {
        return super.removeItem(slot, count);
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        return super.removeItemNoUpdate(slot);
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        super.setItem(slot, stack);
    }

    /** Its menu, as the game's: a spectator can't open one that still has its loot table. */
    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
        if (lootTable != null && player.isSpectator()) {
            return null;
        }
        return super.createMenu(containerId, inventory, player);
    }

    @Override
    public void removeComponentsFromTag(ValueOutput output) {}
}
