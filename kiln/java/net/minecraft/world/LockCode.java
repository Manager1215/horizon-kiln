package net.minecraft.world;

import net.minecraft.advancements.predicates.ItemPredicate;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Kiln's stand-in for {@code LockCode}: a container's lock, an item predicate the opener's main hand must match, as
 * the game's ({@code lock} in the saved data). No lock ({@link #NO_LOCK}) opens for anyone.
 */
public record LockCode(ItemPredicate predicate) {
    public static final LockCode NO_LOCK = new LockCode(null);
    public static final String TAG_LOCK = "lock";

    public boolean canUnlock(Player player) {
        if (predicate == null) {
            return true;
        }
        return !player.isSpectator() && predicate.test(player.getMainHandItem());
    }

    public void addToTag(ValueOutput output) {
        if (this != NO_LOCK && predicate != null) {
            output.store(TAG_LOCK, ItemPredicate.CODEC, predicate);
        }
    }

    public static LockCode fromTag(ValueInput input) {
        return input.read(TAG_LOCK, ItemPredicate.CODEC).map(LockCode::new).orElse(NO_LOCK);
    }
}
