package net.minecraft.world.ticks;

/**
 * Kiln's stand-in for {@code SavedTick} (D-349): a tick as a chunk saves it, a delay instead of a game time. Written by
 * hand for {@link #unpack}, which the generator could not make (its type argument); Lithium's tick scheduler calls it.
 */
public record SavedTick<T>(T type, net.minecraft.core.BlockPos pos, int delay, TickPriority priority) {
    /** The ticks of {@code ticks} whose position lies in {@code chunk}. */
    public static <T> java.util.List<SavedTick<T>> filterTickListForChunk(java.util.List<SavedTick<T>> ticks,
            net.minecraft.world.level.ChunkPos chunk) {
        java.util.List<SavedTick<T>> in = new java.util.ArrayList<>();
        if (ticks == null || chunk == null) return in;
        long key = chunk.pack();
        for (SavedTick<T> t : ticks) {
            if (t != null && t.pos() != null && net.minecraft.world.level.ChunkPos.pack(t.pos()) == key) in.add(t);
        }
        return in;
    }

    /** The tick due {@code delay} after {@code gameTime}, ordered by {@code subTickOrder} within its game tick. */
    public ScheduledTick<T> unpack(long gameTime, long subTickOrder) {
        return new ScheduledTick<>(type, pos, gameTime + delay, priority, subTickOrder);
    }
}
