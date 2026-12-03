package net.minecraft.world.level.entity;

/**
 * Kiln's stand-in for {@code EntityLookup}: a level's entities by id. Kiln's counts what its level knows (D-281):
 * spark's world statistics read {@link #count} through the client level's entity manager.
 */
public class EntityLookup<T extends EntityAccess> {
    private final java.util.function.IntSupplier counted;

    public EntityLookup() {
        this(() -> 0);
    }

    /** Kiln's own: a lookup whose count is what {@code counted} says. */
    public EntityLookup(java.util.function.IntSupplier counted) {
        this.counted = counted;
    }

    public int count() {
        return counted.getAsInt();
    }
}
