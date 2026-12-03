package net.minecraft.world.entity.item;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Kiln's stand-in for {@code ItemEntity}, an item on the ground: its stack, where it lies and its level. Horizon keeps
 * the items in a world and picks them up; Kiln makes one for the game's methods mods' mixins go into ({@link
 * #playerTouch}, at Horizon's {@code item_picked_up}, D-200).
 */
public class ItemEntity extends Entity implements net.minecraft.world.entity.TraceableEntity {
    private ItemStack item = ItemStack.EMPTY;

    public ItemEntity(net.minecraft.world.entity.EntityType<? extends ItemEntity> type, Level level) {
        super();
        this.level = level;
    }

    public ItemEntity(Level level, double x, double y, double z, ItemStack item) {
        this(level, x, y, z, item, 0, 0, 0);
    }

    public ItemEntity(Level level, double x, double y, double z, ItemStack item, double dx, double dy, double dz) {
        super();
        this.level = level;
        this.x = x;
        this.y = y;
        this.z = z;
        this.item = item == null ? ItemStack.EMPTY : item;
    }

    protected ItemEntity() {
        super();
    }

    public ItemStack getItem() {
        return item;
    }

    public void setItem(ItemStack item) {
        this.item = item == null ? ItemStack.EMPTY : item;
    }

    public Entity getOwner() {
        return null;
    }

    /**
     * The game's tick, as far as its lifespan: an item on the ground goes after 6000 ticks (five minutes), the game's
     * constant, which Architectury's mixin turns into its own (D-218). Horizon ticks the level's items; Kiln calls none.
     */
    @Override
    public void tick() {
        super.tick();
        if (age >= 6000 && !level().isClientSide()) {
            discard();
        }
    }

    /** The player a mod's code had touch it (one of the game's items, D-243). */
    private net.minecraft.server.level.ServerPlayer touchedBy;

    /** Kiln's own: one of the game's items on the ground (kiln.WorldItems, D-243), its pickup delay and age. */
    public void kiln$horizon(int pickupDelay, int age) {
        this.pickupDelay = pickupDelay;
        this.age = age;
    }

    /**
     * Kiln's own: this item as the client sees it after a pickup, the same id and position with a copy of its stack,
     * for the take-item packet's handler (D-339): what the client's mixins do with it doesn't change the server's.
     */
    public ItemEntity kiln$copyForClient() {
        ItemEntity copy = new ItemEntity(level, getX(), getY(), getZ(), getItem().copy());
        copy.setId(getId());
        return copy;
    }

    /** Kiln's own: the player a mod's code had pick it up ({@link #playerTouch}), or null. */
    public net.minecraft.server.level.ServerPlayer kiln$touchedBy() {
        return touchedBy;
    }

    /** Ticks since it was dropped. */
    public int getAge() {
        return age;
    }

    /** Whether it can't be picked up yet (a dropped item waits 40 ticks, a broken block's 10). */
    public boolean hasPickUpDelay() {
        return pickupDelay > 0;
    }

    public void setNoPickUpDelay() {
        pickupDelay = 0;
    }

    public void setPickUpDelay(int ticks) {
        pickupDelay = ticks;
    }

    public void setDefaultPickUpDelay() {
        pickupDelay = 10;
    }

    /** Taken out of the level: one of the game's goes when the call ends (kiln.WorldItems). */
    @Override
    public void discard() {
        kiln$removed();
    }

    /**
     * A player touching it: Horizon gives them the item, so the body is the bridge's ({@code item_picked_up}, D-200); a
     * mixin that cancels it at its head keeps the item on the ground. When a mod's code calls it on one of the game's
     * items (easeon-ss-pickupradius pulls the items near a player, D-243), the game's pickup is done when the call
     * ends, as vanilla's: none while it waits for its pickup delay, a server player's only.
     */
    public void playerTouch(Player player) {
        if (!kiln.Bridge.calling("playerTouch")) {
            if (pickupDelay <= 0 && !isRemoved() && !getItem().isEmpty()
                    && player instanceof net.minecraft.server.level.ServerPlayer server) {
                touchedBy = server;
            }
            return;
        }
        kiln.Bridge.body(null, player);
        // Vanilla's calls after the item went into the inventory, in its order, with the stack's count as it was:
        // mixins inject at them (pickup-notifications at awardStat). They do nothing; Horizon did the pickup (D-213).
        ItemStack stack = getItem();
        int count = stack.getCount();
        player.take(this, count);
        player.awardStat(net.minecraft.stats.Stats.ITEM_PICKED_UP.get(stack.getItem()), count);
        player.onItemPickup(this);
    }
    /** A player's attack doesn't hit it, as the game's. */
    @Override
    public boolean isAttackable() {
        return false;
    }

    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    public int age;
    public int pickupDelay;
    private java.util.UUID target;
    protected void defineSynchedData(net.minecraft.network.syncher.SynchedEntityData.Builder p0) { kiln.Missing.called("net.minecraft.world.entity.item.ItemEntity.defineSynchedData"); }
    public static boolean areMergable(net.minecraft.world.item.ItemStack p0, net.minecraft.world.item.ItemStack p1) { kiln.Missing.called("net.minecraft.world.entity.item.ItemEntity.areMergable"); return false; }
    protected void addAdditionalSaveData(net.minecraft.world.level.storage.ValueOutput p0) { kiln.Missing.called("net.minecraft.world.entity.item.ItemEntity.addAdditionalSaveData"); }
    protected void readAdditionalSaveData(net.minecraft.world.level.storage.ValueInput p0) { kiln.Missing.called("net.minecraft.world.entity.item.ItemEntity.readAdditionalSaveData"); }
    public void setTarget(java.util.UUID p0) { kiln.Missing.called("net.minecraft.world.entity.item.ItemEntity.setTarget"); }
    public void setThrower(net.minecraft.world.entity.Entity p0) { kiln.Missing.called("net.minecraft.world.entity.item.ItemEntity.setThrower"); }
    public void makeFakeItem() { kiln.Missing.called("net.minecraft.world.entity.item.ItemEntity.makeFakeItem"); }
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    public void setUnlimitedLifetime() { kiln.Missing.called("net.minecraft.world.entity.item.ItemEntity.setUnlimitedLifetime"); }
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    public void setExtendedLifetime() { kiln.Missing.called("net.minecraft.world.entity.item.ItemEntity.setExtendedLifetime"); }
    // End of what tools/kiln-stubs.py generated.
}
