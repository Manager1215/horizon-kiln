package net.minecraft.server.players;

/**
 * Kiln's stand-in for {@code StoredUserEntry}: one entry of a server's lists of players (its bans, operators, allowed
 * players), as the lists' files keep them (D-328, written by hand: the generated one held no user). Horizon keeps the
 * server's own lists; an entry a mod makes or reads is the mod's.
 */
public abstract class StoredUserEntry<T> {
    private final T user;

    public StoredUserEntry(T user) {
        this.user = user;
    }

    protected StoredUserEntry() {
        this(null);
    }

    public T getUser() {
        return user;
    }

    public boolean hasExpired() {
        return false;
    }

    /** The entry's fields into its object of the list's file (the game's is abstract; Kiln's generated entries add none). */
    protected void serialize(com.google.gson.JsonObject json) {}
}
