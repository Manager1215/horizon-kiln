package kiln;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

/**
 * The mods' settings pages (D-094): a mod's {@code modmenu} entrypoint ({@code ModMenuApi}) gives its config screen, as
 * Mod Menu opens it from the mod's list; the game shows a button for it on the mod's row in Options > Mods, and its
 * click opens the screen over that page ({@link Screens}). The game hears which mods have one ({@code settings <mod
 * id>...}) when that changes.
 */
public final class Settings {
    /** The mods' Mod Menu entrypoints with a config screen of their own, by mod id. */
    private static final Map<String, ModMenuApi> PAGES = new TreeMap<>();
    /** The Mod Menu entrypoints that give other mods' config screens (a config library's: JamLib gives its mods'). */
    private static final List<ModMenuApi> PROVIDERS = new ArrayList<>();

    private Settings() {}

    /** Mod {@code modId}'s {@code modmenu} entrypoint {@code className}: made now, its screen when asked. */
    static void register(String modId, String className) {
        Native.log("Mod Menu entrypoint of " + modId + ": " + className);
        try {
            Class<?> c = Class.forName(className, true, Loader.class.getClassLoader());
            if (!ModMenuApi.class.isAssignableFrom(c)) {
                Native.log(className + " is no ModMenuApi: " + modId + " gets no settings page");
                return;
            }
            ModMenuApi api = (ModMenuApi) instance(c);
            boolean own = c.getMethod("getModConfigScreenFactory").getDeclaringClass() != ModMenuApi.class;
            boolean provides = c.getMethod("getProvidedConfigScreenFactories").getDeclaringClass() != ModMenuApi.class;
            if (!own && !provides) {
                Native.log(modId + " gives Mod Menu no config screen (" + className + "): no settings page");
                return;
            }
            if (own) {
                PAGES.put(modId, api);
                Native.log(modId + " has a settings page");
            }
            if (provides) {
                PROVIDERS.add(api);
                Native.log(modId + " gives other mods' settings pages");
            }
            refresh();
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            Native.log("the settings page of " + modId + " didn't load: " + e);
        }
    }

    /**
     * The entrypoint object: made by its no-argument constructor, or a Kotlin {@code object}'s one instance
     * ({@code INSTANCE}), as Fabric's Kotlin adapter gives it (Fzzy Config's).
     */
    private static Object instance(Class<?> c) throws ReflectiveOperationException {
        try {
            Field single = c.getDeclaredField("INSTANCE");
            if (Modifier.isStatic(single.getModifiers()) && c.isAssignableFrom(single.getType())) {
                single.setAccessible(true);
                return single.get(null);
            }
        } catch (NoSuchFieldException e) {
            // Not a Kotlin object: its constructor.
        }
        Constructor<?> make = c.getDeclaredConstructor();
        make.setAccessible(true);
        return make.newInstance();
    }

    /** The config screens the providers give now, by mod id (they may fill in as their mods register configs). */
    private static Map<String, ConfigScreenFactory<?>> provided() {
        Map<String, ConfigScreenFactory<?>> all = new TreeMap<>();
        for (ModMenuApi api : PROVIDERS) {
            try {
                Map<String, ConfigScreenFactory<?>> some = api.getProvidedConfigScreenFactories();
                if (some != null) {
                    some.forEach(all::putIfAbsent);
                }
            } catch (RuntimeException | LinkageError e) {
                Native.log("a config library's settings pages didn't load: " + e);
            }
        }
        return all;
    }

    /** The game hears which mods have a settings page now. */
    static void refresh() {
        Set<String> ids = new TreeSet<>(PAGES.keySet());
        ids.addAll(provided().keySet());
        Host.send("settings", ids.toArray(String[]::new));
    }

    /** The player pressed the button on mod {@code modId}'s row: its config screen opens, over the game's screen. */
    static void open(String modId) {
        ModMenuApi api = PAGES.get(modId);
        ConfigScreenFactory<?> factory = api != null ? api.getModConfigScreenFactory() : provided().get(modId);
        if (factory == null) {
            Native.log(modId + " has no settings page");
            return;
        }
        Screen screen = factory.create(Screens.open());
        if (screen == null) {
            Native.log("the settings page of " + modId + " gave no screen");
            return;
        }
        Minecraft.getInstance().gui.setScreen(screen);
    }
}
