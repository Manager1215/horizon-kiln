package net.minecraft.world;

import net.minecraft.network.chat.Component;

/** Kiln's stand-in for {@code Nameable}: a thing with a name and maybe a custom one, as the game's. */
public interface Nameable {
    Component getName();

    default boolean hasCustomName() {
        return getCustomName() != null;
    }

    /** The name shown: the game's is the name itself. */
    default Component getDisplayName() {
        return getName();
    }

    default Component getCustomName() {
        return null;
    }
}
