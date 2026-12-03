package kiln;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.io.Reader;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * The mods' {@code preLaunch} entrypoints (D-270), run once, before the game's client is made, as Fabric Loader runs
 * them before the game: in class path order, each by its own {@code onPreLaunch}. A mod that adds a jar to the class
 * path or a mixin config here does it before its own entrypoints and its mixins' targets load. A failure is said and
 * the mod's other entrypoints go on (they fail on their own account if they needed it).
 */
final class PreLaunch {
    private static boolean done;

    private PreLaunch() {}

    static synchronized void run() {
        if (done) {
            return;
        }
        done = true;
        List<String[]> classes;
        try {
            classes = entrypoints(Loader.class.getClassLoader());
        } catch (Exception e) {
            Mixins.say("Kiln couldn't read the mods' preLaunch entrypoints: " + e);
            return;
        }
        if (classes.isEmpty()) {
            return;
        }
        Mixins.started();
        for (String[] entry : classes) {
            String mod = entry[0];
            String className = entry[1];
            int depth = Breadcrumb.enter(mod, "onPreLaunch " + className);
            try {
                Class<?> c = Class.forName(className, true, Loader.class.getClassLoader());
                Object instance = Loader.instance(c);
                java.lang.reflect.Method init = c.getMethod("onPreLaunch");
                init.setAccessible(true);
                init.invoke(instance);
            } catch (Throwable t) {
                Throwable cause = t instanceof java.lang.reflect.InvocationTargetException && t.getCause() != null ? t.getCause() : t;
                Mixins.say("Kiln: " + mod + "'s preLaunch " + className + " failed: " + cause);
            } finally {
                Breadcrumb.leave(depth);
            }
        }
    }

    private static boolean mainRan;

    /**
     * The game client's {@code Main.main}, once (D-282): Kiln's stand-in does nothing, but a mod's mixin at its head
     * (Not Enough Crashes' platform) runs there, as Fabric runs it before the client is made. A failure is said.
     */
    static synchronized void gameMain() {
        if (mainRan) {
            return;
        }
        mainRan = true;
        try {
            Class<?> main = Class.forName("net.minecraft.client.main.Main", true, Loader.class.getClassLoader());
            main.getMethod("main", String[].class).invoke(null, (Object) new String[0]);
        } catch (Throwable t) {
            Throwable cause = t instanceof java.lang.reflect.InvocationTargetException && t.getCause() != null ? t.getCause() : t;
            Mixins.say("Kiln: the game's Main (a mod's mixin in it) failed: " + cause);
        }
    }

    /** Each mod's {@code preLaunch} entrypoint classes, {mod id, class}, in class path order, one manifest per mod id. */
    static List<String[]> entrypoints(ClassLoader loader) throws java.io.IOException {
        List<String[]> out = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        Enumeration<URL> manifests = loader.getResources("fabric.mod.json");
        while (manifests.hasMoreElements()) {
            JsonObject json;
            try (Reader r = new InputStreamReader(manifests.nextElement().openStream(), StandardCharsets.UTF_8)) {
                json = JsonParser.parseReader(r).getAsJsonObject();
            } catch (RuntimeException e) {
                continue;
            }
            JsonElement id = json.get("id");
            if (id == null || !id.isJsonPrimitive() || !seen.add(id.getAsString())) {
                continue;
            }
            out.addAll(read(id.getAsString(), json));
        }
        return out;
    }

    /** The {@code preLaunch} classes of one manifest (each a class name or {@code {"value": ...}}). */
    static List<String[]> read(String mod, JsonObject json) {
        List<String[]> out = new ArrayList<>();
        JsonElement entrypoints = json.get("entrypoints");
        if (entrypoints == null || !entrypoints.isJsonObject()) {
            return out;
        }
        JsonElement list = entrypoints.getAsJsonObject().get("preLaunch");
        if (list == null || !list.isJsonArray()) {
            return out;
        }
        for (JsonElement e : list.getAsJsonArray()) {
            String name = e.isJsonPrimitive() ? e.getAsString()
                    : e.isJsonObject() && e.getAsJsonObject().has("value") ? e.getAsJsonObject().get("value").getAsString() : "";
            if (!name.isEmpty() && !name.contains("::")) {
                out.add(new String[] {mod, name});
            }
        }
        return out;
    }
}
