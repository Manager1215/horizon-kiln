package net.minecraft.world.level.entity;

/**
 * Kiln's stand-in for {@code TransientEntitySectionManager}: the client level's entities (D-281). Kiln's holds a
 * lookup that counts the level's entities; the sections stay the game's (Horizon keeps them).
 */
public class TransientEntitySectionManager<T extends EntityAccess> {
    private EntityLookup<T> entityStorage;
    private EntitySectionStorage<T> sectionStorage;

    public TransientEntitySectionManager(Class<T> type, LevelCallback<T> callback) {
        this.entityStorage = new EntityLookup<>();
    }

    /** Kiln's own: a manager whose lookup counts what {@code counted} says. */
    public TransientEntitySectionManager(java.util.function.IntSupplier counted) {
        this.entityStorage = new EntityLookup<>(counted);
    }

    protected TransientEntitySectionManager() {
        this.entityStorage = new EntityLookup<>();
    }

    public LevelEntityGetter<T> getEntityGetter() {
        kiln.Missing.called("net.minecraft.world.level.entity.TransientEntitySectionManager.getEntityGetter");
        return null;
    }

    public String gatherStats() {
        return entityStorage.count() + ",0,0";
    }
}
