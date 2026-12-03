package net.minecraft.core;

/** Kiln's stand-in for {@code HolderOwner}: what a holder belongs to (a registry, a lookup). */
public interface HolderOwner<T> {
    /** Whether a holder of this owner may be written where {@code owner}'s are read: the same owner only. */
    default boolean canSerializeIn(HolderOwner<T> owner) {
        return owner == this;
    }
}
