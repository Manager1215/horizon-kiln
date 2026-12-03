package net.minecraft.world.ticks;

/**
 * Kiln's stand-in for {@code ScheduledTick} (D-349): a block or fluid tick due at a game time. Written by hand for
 * {@link #toSavedTick}, which the generator could not make (its type argument); Lithium's tick scheduler calls it.
 */
public record ScheduledTick<T>(T type, net.minecraft.core.BlockPos pos, long triggerTick, TickPriority priority,
        long subTickOrder) {
    public ScheduledTick(T type, net.minecraft.core.BlockPos pos, long triggerTick, long subTickOrder) {
        this(type, pos, triggerTick, TickPriority.NORMAL, subTickOrder);
    }

    /** The tick as saved in a chunk: its delay counted from {@code gameTime}. */
    public SavedTick<T> toSavedTick(long gameTime) {
        return new SavedTick<>(type, pos, (int) (triggerTick - gameTime), priority);
    }
}
