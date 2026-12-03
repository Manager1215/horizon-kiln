package net.minecraft.server.packs.repository;

/** Kiln's stand-in for {@code PackCompatibility}: whether a pack was made for this version of the game. */
public enum PackCompatibility {
    TOO_OLD, TOO_NEW, UNKNOWN, COMPATIBLE;

    public boolean isCompatible() {
        return this == COMPATIBLE;
    }
}
