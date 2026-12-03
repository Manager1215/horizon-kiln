package net.minecraft.client.gui.components.debug;

import net.minecraft.util.StringRepresentable;

/**
 * Kiln's stand-in for {@code DebugScreenProfile}: the debug screen's two sets of entries, the game's default and the
 * performance one, which mods add their entries to (Sodium Extra, D-264).
 */
public enum DebugScreenProfile implements StringRepresentable {
    DEFAULT("default", "debug.options.profile.default"),
    PERFORMANCE("performance", "debug.options.profile.performance");

    private final String name;
    private final String translationKey;

    DebugScreenProfile(String name, String translationKey) {
        this.name = name;
        this.translationKey = translationKey;
    }

    public String translationKey() {
        return translationKey;
    }

    @Override
    public String getSerializedName() {
        return name;
    }
}
