package net.minecraft.world.entity;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * Kiln's stand-in for {@code ExperienceOrb}: its value and how many orbs it holds, where it lies. Horizon keeps the orbs
 * in a world and gives them to players; Kiln makes one for the game's method mods' mixins go into ({@link
 * #playerTouch}, at Horizon's {@code experience_orb_pickup}, D-200).
 */
public class ExperienceOrb extends Entity {
    private int value;
    private int count = 1;

    public ExperienceOrb(Level level, double x, double y, double z, int value) {
        super();
        this.level = level;
        this.x = x;
        this.y = y;
        this.z = z;
        this.value = value;
    }

    public ExperienceOrb(Level level, net.minecraft.world.phys.Vec3 pos, net.minecraft.world.phys.Vec3 motion, int value) {
        this(level, pos.x, pos.y, pos.z, value);
    }

    public ExperienceOrb(EntityType<? extends ExperienceOrb> type, Level level) {
        super();
        this.level = level;
    }

    protected ExperienceOrb() {
        super();
    }

    /** Kiln's own: the orb as Horizon's hook tells it. */
    public ExperienceOrb kiln$orb(int value, int count) {
        this.value = value;
        this.count = Math.max(1, count);
        return this;
    }

    public int getValue() {
        return value;
    }

    protected void setValue(int value) {
        this.value = value;
    }

    /** Horizon's answer to whether this orb takes another in ({@code experience_orb_can_merge}, D-296). */
    private boolean kiln$vanillaMerge;
    /** Whether a mod's code discarded it in the bridge's call: a mod that takes the whole orb (Clumps, D-296). */
    private boolean kiln$discarded;

    /** Kiln's own: the orb as Horizon's merge hook tells it, its id and Horizon's answer (D-296). */
    public ExperienceOrb kiln$merging(int id, boolean vanilla) {
        setId(id);
        this.kiln$vanillaMerge = vanilla;
        return this;
    }

    /** Kiln's own: whether a mod's code discarded it during the bridge's call (D-296). */
    public boolean kiln$discarded() {
        return kiln$discarded;
    }

    /** Gone from the world: in a bridge's call, a mod that took the whole orb at once (Clumps' playerTouch). */
    @Override
    public void discard() {
        kiln$discarded = true;
        kiln$removed();
    }

    /**
     * Whether this orb takes {@code other} in (the game's, every 20 ticks and as an orb spawns). Horizon asks it at
     * {@code experience_orb_can_merge}; there the body gives Horizon's answer and a mixin may give another (D-296).
     */
    private boolean canMerge(ExperienceOrb other) {
        if (kiln.Bridge.calling("canMerge")) {
            return kiln.Bridge.body(kiln$vanillaMerge, other);
        }
        return other != this && canMerge(other, getId(), value);
    }

    /** The game's rule: an orb still there, whose id is a multiple of 40 from {@code id}, of the same value. */
    private static boolean canMerge(ExperienceOrb orb, int id, int value) {
        return !orb.isRemoved() && (orb.getId() - id) % 40 == 0 && orb.value == value;
    }

    /** {@code other} taken in: its orbs counted in this one, the younger age kept, it discarded. */
    private void merge(ExperienceOrb other) {
        count += other.count;
        age = Math.min(age, other.age);
        other.discard();
    }

    /**
     * The game's: whether an orb near {@code pos} took a new one of {@code value} in. Horizon merges its orbs itself
     * (asking {@link #canMerge(ExperienceOrb)} at its hook), so here none did.
     */
    private static boolean tryMergeToExisting(net.minecraft.server.level.ServerLevel level,
            net.minecraft.world.phys.Vec3 pos, int value) {
        return false;
    }

    /**
     * The game's: what is left of {@code points} once an item of the player's with mending was repaired with them.
     * Horizon repairs at its pickup, so the item found is none and the points are all left.
     */
    protected int repairPlayerItems(net.minecraft.server.level.ServerPlayer player, int points) {
        java.util.Optional<net.minecraft.world.item.enchantment.EnchantedItemInUse> item =
                net.minecraft.world.item.enchantment.EnchantmentHelper.getRandomItemWith(null, player, stack -> false);
        return item.isPresent() ? points : points;
    }

    /** What it saves: Horizon saves its orbs; this is where the mods' mixins add their own. */
    protected void addAdditionalSaveData(net.minecraft.world.level.storage.ValueOutput output) {}

    /** What it reads back: Horizon reads its orbs; this is where the mods' mixins read their own. */
    @Override
    protected void readAdditionalSaveData(net.minecraft.world.level.storage.ValueInput input) {}

    /** The orbs merged into this one: Horizon's count. */
    public int kiln$count() {
        return count;
    }

    /** The largest orb size not above {@code value}, as vanilla splits experience into orbs. */
    public static int getExperienceValue(int value) {
        int[] sizes = {2477, 1237, 617, 307, 149, 73, 37, 17, 7, 3};
        for (int size : sizes) {
            if (value >= size) {
                return size;
            }
        }
        return 1;
    }

    /**
     * A player touching it: Horizon gives them the experience, so the body is the bridge's ({@code
     * experience_orb_pickup}, D-200); a mixin that cancels it at its head leaves the orb. When a mod calls it, nothing
     * is given.
     */
    public void playerTouch(Player player) {
        if (kiln.Bridge.calling("playerTouch")) {
            kiln.Bridge.body(null, player);
            // Vanilla's call as the orb is taken, where mixins inject (pickup-notifications at take). It does nothing;
            // Horizon gave the experience (D-213).
            player.take(this, 1);
        }
    }
    /**
     * The game's: {@code amount} points of experience dropped at {@code pos} as orbs. The game makes the orb (one of
     * that value; the game's split into several sizes changes only how they look): the {@code orb} effect, done once
     * the call is over (D-243: easeon-ss-xpbooster).
     */
    public static void award(net.minecraft.server.level.ServerLevel level, net.minecraft.world.phys.Vec3 pos, int amount) {
        if (amount > 0 && pos != null && kiln.Server.inCall()) {
            kiln.Server.effect("orb " + pos.x + " " + pos.y + " " + pos.z + " " + amount);
        }
    }

    /** A player's attack doesn't hit it, as the game's. */
    @Override
    public boolean isAttackable() {
        return false;
    }

    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    private int age;
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    public static void awardWithDirection(net.minecraft.server.level.ServerLevel p0, net.minecraft.world.phys.Vec3 p1, net.minecraft.world.phys.Vec3 p2, int p3) { kiln.Missing.called("net.minecraft.world.entity.ExperienceOrb.awardWithDirection"); }
    // End of what tools/kiln-stubs.py generated.
}
