package net.fabricmc.fabric.impl.client.rendering.hud;

import java.util.function.Function;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.resources.Identifier;

/**
 * Kiln's stand-in for Fabric's {@code HudElementRegistryImpl}, which some mods call instead of the API (TslatEntityStatus):
 * the same layers as {@link HudElementRegistry}, which it hands each call to (D-252).
 */
public final class HudElementRegistryImpl {
    private HudElementRegistryImpl() {}

    public static void addFirst(Identifier id, HudElement element) {
        HudElementRegistry.addFirst(id, element);
    }

    public static void addLast(Identifier id, HudElement element) {
        HudElementRegistry.addLast(id, element);
    }

    public static void attachElementBefore(Identifier before, Identifier id, HudElement element) {
        HudElementRegistry.attachElementBefore(before, id, element);
    }

    public static void attachElementAfter(Identifier after, Identifier id, HudElement element) {
        HudElementRegistry.attachElementAfter(after, id, element);
    }

    public static void removeElement(Identifier id) {
        HudElementRegistry.removeElement(id);
    }

    public static void replaceElement(Identifier id, Function<HudElement, HudElement> replacer) {
        HudElementRegistry.replaceElement(id, replacer);
    }
}
