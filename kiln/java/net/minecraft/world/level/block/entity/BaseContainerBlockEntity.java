package net.minecraft.world.level.block.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.LockCode;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.Nameable;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Kiln's stand-in for {@code BaseContainerBlockEntity}: a block entity whose slots are its {@link #getItems} list,
 * as the game's: a slot read, taken or set there (Bartering Station's slots, D-319), its custom name, its lock and
 * its menu, the subclass's {@link #createMenu(int, Inventory)} when the lock lets the player in (Enchanting
 * Infuser's and other mods' containers, D-326). The game's abstract members a subclass gives
 * ({@code getDefaultName}, {@code setItems}, {@code createMenu(int, Inventory)}) have plain bodies here, so the
 * generated subclasses that lack them still compile; a mod's override wins.
 */
public abstract class BaseContainerBlockEntity extends BlockEntity implements Container, MenuProvider, Nameable {
    public LockCode lockKey = LockCode.NO_LOCK;
    private Component name;

    protected BaseContainerBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    /** Kiln's own: for the generated stand-ins that extend it (kiln/java-gen). */
    protected BaseContainerBlockEntity() {
        this(null, null, null);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        lockKey = LockCode.fromTag(input);
        name = parseCustomNameSafe(input, "CustomName");
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        lockKey.addToTag(output);
        output.storeNullable("CustomName", ComponentSerialization.CODEC, name);
    }

    protected abstract NonNullList<ItemStack> getItems();

    protected void setItems(NonNullList<ItemStack> items) {
        NonNullList<ItemStack> mine = getItems();
        for (int slot = 0; slot < mine.size(); slot++) {
            mine.set(slot, slot < items.size() ? items.get(slot) : ItemStack.EMPTY);
        }
    }

    /** The name it has when none was given: the subclass's (the game's is abstract). */
    protected Component getDefaultName() {
        return Component.translatable("container.inventory");
    }

    /** The menu of its slots: the subclass's (the game's is abstract). */
    protected AbstractContainerMenu createMenu(int id, Inventory inventory) {
        return null;
    }

    @Override
    public Component getName() {
        return name != null ? name : getDefaultName();
    }

    @Override
    public Component getDisplayName() {
        return getName();
    }

    @Override
    public Component getCustomName() {
        return name;
    }

    /** Whether the lock lets {@code player} in; if not, they are told it is locked. */
    public boolean canOpen(Player player) {
        if (lockKey.canUnlock(player)) {
            return true;
        }
        sendChestLockedNotifications(getBlockPos() == null ? null : net.minecraft.world.phys.Vec3.atCenterOf(getBlockPos()),
                player, getDisplayName());
        return false;
    }

    /** Tells the player the container is locked (the game also plays its sound, which is Horizon's). */
    public static void sendChestLockedNotifications(net.minecraft.world.phys.Vec3 pos, Player player, Component name) {
        player.sendSystemMessage(Component.translatable("container.isLocked", name));
    }

    @Override
    public int getContainerSize() {
        return getItems().size();
    }

    @Override
    public boolean isEmpty() {
        for (ItemStack stack : getItems()) {
            if (!stack.isEmpty()) {
                return false;
            }
        }
        return true;
    }

    @Override
    public ItemStack getItem(int slot) {
        return getItems().get(slot);
    }

    @Override
    public ItemStack removeItem(int slot, int count) {
        ItemStack taken = ContainerHelper.removeItem(getItems(), slot, count);
        if (!taken.isEmpty()) {
            setChanged();
        }
        return taken;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        return ContainerHelper.takeItem(getItems(), slot);
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        getItems().set(slot, stack);
        int max = getMaxStackSize(stack);
        if (!stack.isEmpty() && stack.getCount() > max) {
            stack.setCount(max);
        }
        setChanged();
    }

    @Override
    public boolean stillValid(Player player) {
        return Container.stillValidBlockEntity(this, player);
    }

    @Override
    public void clearContent() {
        getItems().clear();
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return canOpen(player) ? createMenu(id, inventory) : null;
    }

    protected net.minecraft.world.level.storage.loot.LootContext getLootContext(net.minecraft.server.level.ServerLevel level) {
        return null;
    }
}
