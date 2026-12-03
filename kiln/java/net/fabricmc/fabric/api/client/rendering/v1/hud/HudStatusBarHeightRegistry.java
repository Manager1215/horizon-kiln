package net.fabricmc.fabric.api.client.rendering.v1.hud;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Function;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

/**
 * Kiln's stand-in for Fabric's {@code HudStatusBarHeightRegistry}: the status bars mods stack above the hotbar, on its
 * left (health, armour) and its right (food, air), each with its height, so a mod places its own bar above them.
 * Horizon draws the game's bars itself and Kiln doesn't know their heights, so only the mods' own bars count: an
 * element's height is its provider's for the local player, and the height up to it is the sum of those registered
 * before it on its side, it included (D-235).
 */
public final class HudStatusBarHeightRegistry {
    private static final Map<Identifier, StatusBarHeightProvider> LEFT = new LinkedHashMap<>();
    private static final Map<Identifier, StatusBarHeightProvider> RIGHT = new LinkedHashMap<>();

    private HudStatusBarHeightRegistry() {}

    public static synchronized void addLeft(Identifier id, StatusBarHeightProvider provider) {
        LEFT.put(id, provider);
    }

    public static synchronized void addRight(Identifier id, StatusBarHeightProvider provider) {
        RIGHT.put(id, provider);
    }

    public static synchronized void replaceLeft(Identifier id,
            Function<StatusBarHeightProvider, StatusBarHeightProvider> replacer) {
        LEFT.computeIfPresent(id, (k, old) -> replacer.apply(old));
    }

    public static synchronized void replaceRight(Identifier id,
            Function<StatusBarHeightProvider, StatusBarHeightProvider> replacer) {
        RIGHT.computeIfPresent(id, (k, old) -> replacer.apply(old));
    }

    /** The height of the bars below and with {@code id}'s on its side; 0 for one no mod registered. */
    public static synchronized int getHeight(Identifier id) {
        Map<Identifier, StatusBarHeightProvider> side = LEFT.containsKey(id) ? LEFT : RIGHT;
        if (!side.containsKey(id)) {
            return 0;
        }
        int height = 0;
        for (Map.Entry<Identifier, StatusBarHeightProvider> e : side.entrySet()) {
            height += height(e.getValue());
            if (e.getKey().equals(id)) {
                break;
            }
        }
        return height;
    }

    /** The height of {@code id}'s bar alone; 0 for one no mod registered. */
    public static synchronized int getElementHeight(Identifier id) {
        StatusBarHeightProvider provider = LEFT.containsKey(id) ? LEFT.get(id) : RIGHT.get(id);
        return provider == null ? 0 : height(provider);
    }

    private static int height(StatusBarHeightProvider provider) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft == null || minecraft.player == null) {
            return 0;
        }
        try {
            return Math.max(0, provider.getStatusBarHeight(minecraft.player));
        } catch (RuntimeException e) {
            return 0;
        }
    }
}
