package net.minecraft.client.resources.language;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.SortedMap;
import java.util.TreeMap;

/**
 * Kiln's stand-in for {@code LanguageManager}: the language the game shows, as it said with the tick, and the
 * languages it has, from its prepared resources' {@code assets/pack.mcmeta} (its {@code language} section, as the
 * game's own pack declares them). A mod's {@link #setSelected} goes to Horizon, which loads that language's text as
 * vanilla's {@code setSelected} and reload do; the options' language (the player's own) stays (D-251).
 */
public class LanguageManager {
    private static final LanguageInfo DEFAULT_LANGUAGE = new LanguageInfo("US", "English", false);
    private String selected = "en_us";
    /** The language a mod selected, until the game shows it (or gives up waiting for it). */
    private String asked;
    private int waited;
    /** The game's field and type (Language Reload shadows it, D-319). */
    private java.util.Map<String, LanguageInfo> languages;

    public String getSelected() {
        return selected;
    }

    /**
     * The game's languages by code; without its resources, the one it shows and {@code en_us} (the mods' own texts
     * fall back to it). REI lists them for its search's input methods (D-215).
     */
    public synchronized SortedMap<String, LanguageInfo> getLanguages() {
        if (languages == null) {
            languages = read(System.getProperty("kiln.resources", ""));
        }
        SortedMap<String, LanguageInfo> all = new TreeMap<>(languages);
        all.putIfAbsent("en_us", DEFAULT_LANGUAGE);
        all.putIfAbsent(selected, new LanguageInfo("", selected, false));
        return all;
    }

    public LanguageInfo getLanguage(String code) {
        return code == null ? null : getLanguages().get(code);
    }

    /** The language the game shows from now on: Horizon's to load (kiln.Back's {@code language}). */
    public void setSelected(String code) {
        if (code == null || !code.matches("[a-z0-9_]+") || code.equals(selected)) {
            return;
        }
        selected = code;
        asked = code;
        waited = 0;
        kiln.Back.act("language", code);
    }

    /**
     * The game reloads the language's text itself once Horizon took the change: nothing more to do here. It makes the
     * game's list of the languages it loads (English first, then the one chosen), so a mod's mixin that reads that
     * local applies (Jade's, D-324); Kiln doesn't call it.
     */
    public void onResourceManagerReload(net.minecraft.server.packs.resources.ResourceManager resources) {
        java.util.List<String> languageStack = new java.util.ArrayList<>(2);
        languageStack.add("en_us");
        if (!"en_us".equals(selected)) {
            languageStack.add(selected);
        }
        kiln$stack = languageStack;
    }

    /** Kiln's own: the languages {@link #onResourceManagerReload} listed last. */
    private java.util.List<String> kiln$stack = java.util.List.of("en_us");

    /**
     * Kiln's own: the language the game shows, as it said with the tick. A mod's change waits for the game to take
     * it, a second at most ({@code kiln.Back.PATIENCE}): the tick after the change may still say the old one.
     */
    public void kiln$selected(String code) {
        if (code == null || code.isEmpty()) {
            return;
        }
        if (asked != null && !code.equals(asked) && ++waited <= 20) {
            return;
        }
        asked = null;
        selected = code;
    }

    /** The {@code language} section of the resources' {@code assets/pack.mcmeta}; empty without it. */
    static SortedMap<String, LanguageInfo> read(String resources) {
        SortedMap<String, LanguageInfo> found = new TreeMap<>();
        if (resources.isEmpty()) {
            return found;
        }
        Path file = Path.of(resources, "assets", "pack.mcmeta");
        if (!Files.isRegularFile(file)) {
            return found;
        }
        try (Reader in = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            JsonElement root = JsonParser.parseReader(in);
            JsonElement section = root.isJsonObject() ? root.getAsJsonObject().get("language") : null;
            if (section != null && section.isJsonObject()) {
                for (Map.Entry<String, JsonElement> e : section.getAsJsonObject().entrySet()) {
                    if (!e.getValue().isJsonObject()) {
                        continue;
                    }
                    JsonObject o = e.getValue().getAsJsonObject();
                    found.put(e.getKey(), new LanguageInfo(text(o, "region"), text(o, "name"),
                            o.has("bidirectional") && o.get("bidirectional").getAsBoolean()));
                }
            }
        } catch (java.io.IOException | RuntimeException e) {
            System.err.println("Kiln: the game's languages (" + file + "): " + e);
        }
        return found;
    }

    private static String text(JsonObject o, String key) {
        JsonElement v = o.get(key);
        return v != null && v.isJsonPrimitive() ? v.getAsString() : "";
    }
}
