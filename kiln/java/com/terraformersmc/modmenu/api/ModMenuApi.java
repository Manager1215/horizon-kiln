package com.terraformersmc.modmenu.api;

import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Kiln's stand-in for Mod Menu's {@code ModMenuApi}: a mod's {@code modmenu} entrypoint, whose config screen Kiln opens
 * from the mod's row in the game's Options > Mods ({@link kiln.Settings}). Kiln's class is the one loaded, also when
 * Mod Menu itself is there, so it has all of Mod Menu's members, as its own API has them (D-353): the statics go to Mod
 * Menu's classes when it is there.
 */
public interface ModMenuApi {
    /** Mod Menu's list of mods over {@code previous}, when Mod Menu is there; else none. */
    static Screen createModsScreen(Screen previous) {
        try {
            Class<?> c = Class.forName("com.terraformersmc.modmenu.gui.ModsScreen", true, kiln.Loader.class.getClassLoader());
            return (Screen) c.getConstructor(Screen.class).newInstance(previous);
        } catch (ReflectiveOperationException | LinkageError e) {
            return null;
        }
    }

    /** The text of Mod Menu's Mods button, when Mod Menu is there; else "Mods". */
    static Component createModsButtonText() {
        try {
            Class<?> c = Class.forName("com.terraformersmc.modmenu.ModMenu", true, kiln.Loader.class.getClassLoader());
            return (Component) c.getMethod("createModsButtonText", boolean.class).invoke(null, true);
        } catch (ReflectiveOperationException | LinkageError e) {
            return Component.translatable("modmenu.title");
        }
    }

    default ConfigScreenFactory<?> getModConfigScreenFactory() {
        return screen -> null;
    }

    default UpdateChecker getUpdateChecker() {
        return null;
    }

    default Map<String, ConfigScreenFactory<?>> getProvidedConfigScreenFactories() {
        return Map.of();
    }

    default Map<String, UpdateChecker> getProvidedUpdateCheckers() {
        return Map.of();
    }

    default void attachModpackBadges(Consumer<String> consumer) {}
}
