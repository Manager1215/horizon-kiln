package kiln;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Enumeration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.loader.api.ModContainer;
import net.fabricmc.loader.api.Version;
import net.fabricmc.loader.api.metadata.ModMetadata;

/**
 * The mods on Java's class path, as Fabric Loader lists them: one for each fabric.mod.json, each id once, and the
 * ones Fabric Loader lists of its own, which mods look up for their versions (D-098): the game ({@code minecraft}),
 * {@code java}, {@code fabricloader}, and the Fabric API Kiln stands in for.
 */
public final class Mods {
    private static List<ModContainer> all;

    private Mods() {}

    public static synchronized List<ModContainer> all() {
        if (all == null) {
            List<ModContainer> found = new ArrayList<>();
            found.add(container("minecraft", "26.3", "Minecraft", "Minecraft 26.3, as Horizon runs it"));
            found.add(container("java", Runtime.version().feature() + "." + Runtime.version().interim() + "."
                    + Runtime.version().update(), "Java", "The Java Kiln runs the mods in"));
            found.add(container("fabricloader", "0.20.1", "Fabric Loader", "Kiln stands in for Fabric Loader"));
            found.add(container("fabric-api", "0.165.0+26.3", "Fabric API", "Kiln stands in for the Fabric API"));
            Map<String, JsonObject> modules = new LinkedHashMap<>();
            try {
                Enumeration<URL> manifests = Mods.class.getClassLoader().getResources("fabric.mod.json");
                while (manifests.hasMoreElements()) {
                    URL manifest = manifests.nextElement();
                    try (Reader r = new InputStreamReader(manifest.openStream(), StandardCharsets.UTF_8)) {
                        JsonObject json = JsonParser.parseReader(r).getAsJsonObject();
                        carried(manifest, json, modules);
                        String id = text(json, "id");
                        if (!id.isEmpty() && found.stream().noneMatch(m -> m.getMetadata().getId().equals(id))) {
                            found.add(container(id, text(json, "version"), text(json, "name"),
                                    text(json, "description"), json.get("icon"), manifest, json));
                            if (json.get("entrypoints") instanceof JsonObject e) {
                                ENTRYPOINTS.put(id, e);
                            }
                        }
                    } catch (RuntimeException e) {
                        Host.send("log", "a fabric.mod.json Kiln can't read: " + e);
                    }
                }
            } catch (IOException e) {
                Host.send("log", "Kiln can't list the mods: " + e);
            }
            modules.forEach((id, json) -> {
                if (found.stream().noneMatch(m -> m.getMetadata().getId().equals(id))) {
                    found.add(container(id, text(json, "version"), text(json, "name"), text(json, "description"),
                            json.get("icon"), null, json));
                }
            });
            all = Collections.unmodifiableList(found);
        }
        return all;
    }

    /** How deep jars inside jars are followed for the Fabric API's modules (the real fabric-api jar nests its own). */
    private static final int NESTED_DEPTH = 3;

    /**
     * The Fabric API's modules the mod of {@code manifest} carries (its {@code jars}, and theirs), into {@code
     * modules} by id, the newest of each, as Fabric Loader keeps one copy (D-252, D-312). Kiln leaves their jars off
     * Java's class path, for its own Fabric API stands in for them; Fabric still lists each as a loaded mod, so a mod
     * that carries {@code fabric-rendering-v1} and asks {@code isModLoaded} for it, or reads its version, gets the
     * answer it would under Fabric.
     */
    private static void carried(URL manifest, JsonObject json, Map<String, JsonObject> modules) {
        String where = manifest.toString();
        if (!where.endsWith("fabric.mod.json")) {
            return;
        }
        String base = where.substring(0, where.length() - "fabric.mod.json".length());
        for (com.google.gson.JsonElement nested : jars(json)) {
            String file = nested.isJsonObject() ? text(nested.getAsJsonObject(), "file") : "";
            if (file.isEmpty()) {
                continue;
            }
            try {
                java.net.URLConnection c = new URL(base + file).openConnection();
                c.setUseCaches(false);
                try (java.io.InputStream in = c.getInputStream()) {
                    modules(in.readAllBytes(), modules, 1);
                }
            } catch (IOException | RuntimeException e) {
                // A nested jar Kiln can't read: the runtime left it alone too.
            }
        }
    }

    private static void modules(byte[] jar, Map<String, JsonObject> modules, int depth) throws IOException {
        Map<String, byte[]> nested = new LinkedHashMap<>();
        JsonObject json = null;
        try (java.util.zip.ZipInputStream zip = new java.util.zip.ZipInputStream(
                new java.io.ByteArrayInputStream(jar))) {
            for (java.util.zip.ZipEntry e; (e = zip.getNextEntry()) != null; ) {
                if (e.getName().equals("fabric.mod.json")) {
                    json = JsonParser.parseString(new String(zip.readAllBytes(), StandardCharsets.UTF_8))
                            .getAsJsonObject();
                } else if (depth < NESTED_DEPTH && e.getName().startsWith("META-INF/jars/")
                        && e.getName().endsWith(".jar")) {
                    nested.put(e.getName(), zip.readAllBytes());
                }
            }
        }
        // Only the Fabric API's own modules (as the runtime's `nested_jars` tells them): a library a mod carries is on
        // the class path and lists itself.
        if (json == null || !fabricApiModule(json)) {
            return;
        }
        String id = text(json, "id");
        JsonObject kept = modules.get(id);
        if (!id.isEmpty() && (kept == null
                || Versions.compare(Versions.of(text(json, "version")), Versions.of(text(kept, "version"))) > 0)) {
            modules.put(id, json);
        }
        for (com.google.gson.JsonElement entry : jars(json)) {
            String file = entry.isJsonObject() ? text(entry.getAsJsonObject(), "file") : "";
            if (nested.get(file) != null) {
                modules(nested.get(file), modules, depth + 1);
            }
        }
    }

    /** A fabric.mod.json's {@code jars}: none where it has none, or not as a list. */
    private static Iterable<com.google.gson.JsonElement> jars(JsonObject json) {
        return json.get("jars") instanceof com.google.gson.JsonArray list ? list : java.util.List.of();
    }

    /** A fabric.mod.json of the Fabric API or one of its modules: each module's says its lifecycle (D-252). */
    static boolean fabricApiModule(JsonObject json) {
        return text(json, "id").equals("fabric-api") || json.get("custom") instanceof JsonObject custom
                && custom.has("fabric-api:module-lifecycle");
    }

    /** Each mod's {@code entrypoints} as its fabric.mod.json has them, by mod id, in the mods' order. */
    private static final Map<String, JsonObject> ENTRYPOINTS = new LinkedHashMap<>();

    /**
     * The entrypoints of {@code key} the mods' fabric.mod.json files name (JEI's {@code jei_mod_plugin}, D-152): each
     * the mod's id and the class (or {@code Class::member}) as written, a string or an object's {@code value}.
     */
    public static synchronized List<String[]> entrypoints(String key) {
        all();
        List<String[]> found = new ArrayList<>();
        ENTRYPOINTS.forEach((id, e) -> {
            if (e.get(key) instanceof com.google.gson.JsonArray list) {
                for (com.google.gson.JsonElement entry : list) {
                    String value = entry.isJsonPrimitive() ? entry.getAsString()
                            : entry.isJsonObject() ? text(entry.getAsJsonObject(), "value") : "";
                    if (!value.isEmpty()) {
                        found.add(new String[] {id, value});
                    }
                }
            }
        });
        return found;
    }

    private static String text(JsonObject json, String key) {
        return json.has(key) && json.get(key).isJsonPrimitive() ? json.get(key).getAsString() : "";
    }

    private static ModContainer container(String id, String version, String name, String description) {
        return container(id, version, name, description, null, null, new JsonObject());
    }

    /**
     * A mod Fabric Loader lists: its fabric.mod.json's fields, its {@code icon} (a path, or paths by size) and where
     * that file is ({@code manifest}, its URL in the jar), for its files ({@code findPath}): a config screen's or
     * JEI's mod icons (D-179). The rest of the file ({@code json}) as Fabric reads it: authors, provides, custom values,
     * dependencies (D-253); its version a semantic one where it reads as one.
     */
    private static ModContainer container(String id, String version, String name, String description,
            com.google.gson.JsonElement icon, URL manifest, JsonObject json) {
        Version v = Versions.of(version);
        java.util.List<String> provides = ModJson.strings(json, "provides");
        java.util.List<net.fabricmc.loader.api.metadata.Person> authors = ModJson.people(json, "authors");
        java.util.List<net.fabricmc.loader.api.metadata.Person> contributors = ModJson.people(json, "contributors");
        net.fabricmc.loader.api.metadata.ContactInformation contact = ModJson.contact(json.get("contact"));
        java.util.List<String> license = ModJson.strings(json, "license");
        net.fabricmc.loader.api.metadata.ModEnvironment environment = ModJson.environment(json);
        java.util.List<net.fabricmc.loader.api.metadata.ModDependency> dependencies = ModJson.dependencies(json);
        Map<String, net.fabricmc.loader.api.metadata.CustomValue> custom = ModJson.custom(json);
        ModMetadata metadata = new ModMetadata() {
            @Override
            public java.util.Collection<String> getProvides() {
                return provides;
            }

            @Override
            public java.util.Collection<net.fabricmc.loader.api.metadata.Person> getAuthors() {
                return authors;
            }

            @Override
            public java.util.Collection<net.fabricmc.loader.api.metadata.Person> getContributors() {
                return contributors;
            }

            @Override
            public net.fabricmc.loader.api.metadata.ContactInformation getContact() {
                return contact;
            }

            @Override
            public java.util.Collection<String> getLicense() {
                return license;
            }

            @Override
            public net.fabricmc.loader.api.metadata.ModEnvironment getEnvironment() {
                return environment;
            }

            @Override
            public java.util.Collection<net.fabricmc.loader.api.metadata.ModDependency> getDependencies() {
                return dependencies;
            }

            @Override
            public Map<String, net.fabricmc.loader.api.metadata.CustomValue> getCustomValues() {
                return custom;
            }

            @Override
            public String getId() {
                return id;
            }

            @Override
            public Version getVersion() {
                return v;
            }

            @Override
            public String getName() {
                return name.isEmpty() ? id : name;
            }

            @Override
            public String getDescription() {
                return description;
            }

            @Override
            public java.util.Optional<String> getIconPath(int size) {
                return Mods.iconPath(icon, size);
            }
        };
        return new ModContainer() {
            @Override
            public ModMetadata getMetadata() {
                return metadata;
            }

            @Override
            public java.util.Optional<java.nio.file.Path> findPath(String file) {
                if (manifest == null) {
                    return "minecraft".equals(id) ? Mods.gameFile(file) : java.util.Optional.empty();
                }
                return Mods.findPath(id, manifest, file);
            }

            @Override
            public java.util.List<java.nio.file.Path> getRootPaths() {
                if (manifest == null) {
                    return "minecraft".equals(id) ? Mods.gameModRoot().map(java.util.List::of).orElse(java.util.List.of())
                            : java.util.List.of();
                }
                return Mods.root(manifest).map(java.util.List::of).orElse(java.util.List.of());
            }

            @Override
            public net.fabricmc.loader.api.metadata.ModOrigin getOrigin() {
                return Mods.origin(id, manifest);
            }
        };
    }

    /**
     * Fabric's {@code ModOrigin} of mod {@code id}: the folder or jar its fabric.mod.json ({@code manifest}) is in, a
     * {@code PATH}; {@code UNKNOWN} without one (Kiln's own containers: Minecraft, Java, the loader).
     */
    public static net.fabricmc.loader.api.metadata.ModOrigin origin(String id, URL manifest) {
        java.util.List<java.nio.file.Path> paths = origin(manifest).map(java.util.List::of).orElse(java.util.List.of());
        return new net.fabricmc.loader.api.metadata.ModOrigin() {
            @Override
            public Kind getKind() {
                return paths.isEmpty() ? Kind.UNKNOWN : Kind.PATH;
            }

            @Override
            public java.util.List<java.nio.file.Path> getPaths() {
                if (paths.isEmpty()) {
                    throw new UnsupportedOperationException("the mod " + id + " has no path Kiln knows");
                }
                return paths;
            }

            @Override
            public String getParentModId() {
                throw new UnsupportedOperationException("the mod " + id + " is not nested");
            }

            @Override
            public String getParentSubLocation() {
                throw new UnsupportedOperationException("the mod " + id + " is not nested");
            }

            @Override
            public String toString() {
                return paths.isEmpty() ? "unknown" : paths.get(0).toString();
            }
        };
    }

    /** The folder or jar file the mod whose fabric.mod.json is {@code manifest} comes from, as Fabric's ModOrigin. */
    static java.util.Optional<java.nio.file.Path> origin(URL manifest) {
        if (manifest == null) {
            return java.util.Optional.empty();
        }
        String where = manifest.toString();
        String base = where.substring(0, where.length() - "fabric.mod.json".length());
        try {
            if (base.startsWith("file:")) {
                return java.util.Optional.of(java.nio.file.Path.of(java.net.URI.create(base)));
            }
            if (base.startsWith("jar:file:") && base.endsWith("!/")) {
                return java.util.Optional.of(
                        java.nio.file.Path.of(java.net.URI.create(base.substring(4, base.length() - 2))));
            }
        } catch (RuntimeException e) {
            // A URL Java's paths can't take: no origin.
        }
        return java.util.Optional.empty();
    }

    /**
     * The game's own files as its jar has them ({@code data/minecraft/worldgen/...}, {@code assets/...}): the folder of
     * the game's prepared resources, when the game said where they are (D-314). A library that reads the game's
     * structure sets through the {@code minecraft} container finds them there (Cristel Lib).
     */
    static java.util.Optional<java.nio.file.Path> gameRoot() {
        String resources = System.getProperty("kiln.resources", "");
        if (resources.isEmpty()) {
            return java.util.Optional.empty();
        }
        java.nio.file.Path root = java.nio.file.Path.of(resources);
        return java.nio.file.Files.isDirectory(root) ? java.util.Optional.of(root) : java.util.Optional.empty();
    }

    private static java.util.Optional<java.nio.file.Path> gameModRoot;

    /**
     * The {@code minecraft} container's root (D-343): the game's prepared resources without the namespaces of the Java
     * mods, which the prepared resources also carry (their imported content) but each mod's own jar holds already. A
     * library that reads every mod's root (WorldWeaver's block definitions) would find a mod's files twice and refuse
     * them. A folder of links to the rest, made once; the resources folder itself where links can't be made.
     */
    static synchronized java.util.Optional<java.nio.file.Path> gameModRoot() {
        if (gameModRoot == null) {
            gameModRoot = gameRoot().map(Mods::withoutModNamespaces);
        }
        return gameModRoot;
    }

    private static java.nio.file.Path withoutModNamespaces(java.nio.file.Path root) {
        java.util.Set<String> mods = new java.util.HashSet<>();
        for (ModContainer mod : all()) {
            String id = mod.getMetadata().getId();
            if (!id.equals("minecraft")) {
                mods.add(id);
            }
        }
        try (java.util.stream.Stream<java.nio.file.Path> top = java.nio.file.Files.list(root)) {
            java.nio.file.Path view = java.nio.file.Files.createTempDirectory("kiln-game-root");
            for (java.nio.file.Path entry : top.toList()) {
                java.nio.file.Path name = entry.getFileName();
                boolean byNamespace = (name.toString().equals("data") || name.toString().equals("assets"))
                        && java.nio.file.Files.isDirectory(entry);
                if (!byNamespace) {
                    java.nio.file.Files.createSymbolicLink(view.resolve(name.toString()), entry);
                    continue;
                }
                java.nio.file.Path folder = java.nio.file.Files.createDirectory(view.resolve(name.toString()));
                try (java.util.stream.Stream<java.nio.file.Path> namespaces = java.nio.file.Files.list(entry)) {
                    for (java.nio.file.Path ns : namespaces.toList()) {
                        if (!mods.contains(ns.getFileName().toString())) {
                            java.nio.file.Files.createSymbolicLink(folder.resolve(ns.getFileName().toString()), ns);
                        }
                    }
                }
            }
            return view;
        } catch (IOException | RuntimeException e) {
            return root;
        }
    }

    static java.util.Optional<java.nio.file.Path> gameFile(String file) {
        String name = file.startsWith("/") ? file.substring(1) : file;
        return gameRoot().map(root -> root.resolve(name)).filter(java.nio.file.Files::exists);
    }

    /** The mod's root as Fabric's getRootPaths: its folder, or its jar's root through Java's zip file system. */
    static synchronized java.util.Optional<java.nio.file.Path> root(URL manifest) {
        java.util.Optional<java.nio.file.Path> origin = origin(manifest);
        if (origin.isEmpty() || java.nio.file.Files.isDirectory(origin.get())) {
            return origin;
        }
        java.nio.file.Path jar = origin.get();
        try {
            java.nio.file.FileSystem fs = JARS.get(jar);
            if (fs == null) {
                fs = java.nio.file.FileSystems.newFileSystem(jar);
                JARS.put(jar, fs);
            }
            return java.util.Optional.of(fs.getPath("/"));
        } catch (IOException | RuntimeException e) {
            return java.util.Optional.empty();
        }
    }

    /**
     * Fabric Loader's choice of a mod's icon for {@code size}: the one path, or of the paths by size the smallest at
     * least that large, else the largest.
     */
    static java.util.Optional<String> iconPath(com.google.gson.JsonElement icon, int size) {
        if (icon == null || icon.isJsonNull()) {
            return java.util.Optional.empty();
        }
        if (icon.isJsonPrimitive()) {
            return java.util.Optional.of(icon.getAsString());
        }
        if (!(icon instanceof JsonObject sizes)) {
            return java.util.Optional.empty();
        }
        String best = null, largest = null;
        int bestSize = Integer.MAX_VALUE, largestSize = Integer.MIN_VALUE;
        for (Map.Entry<String, com.google.gson.JsonElement> e : sizes.entrySet()) {
            int s;
            try {
                s = Integer.parseInt(e.getKey());
            } catch (NumberFormatException x) {
                continue;
            }
            if (!e.getValue().isJsonPrimitive()) {
                continue;
            }
            if (s >= size && s < bestSize) {
                bestSize = s;
                best = e.getValue().getAsString();
            }
            if (s > largestSize) {
                largestSize = s;
                largest = e.getValue().getAsString();
            }
        }
        return java.util.Optional.ofNullable(best != null ? best : largest);
    }

    /** The jars' file systems, by jar, opened once. */
    private static final Map<java.nio.file.Path, java.nio.file.FileSystem> JARS = new java.util.HashMap<>();
    private static java.nio.file.Path copies;

    /**
     * File {@code file} of the mod whose fabric.mod.json is {@code manifest}: in its folder, or in its jar (through
     * Java's zip file system, or a copy of the file where Java has none), as Fabric Loader's {@code findPath}.
     */
    static synchronized java.util.Optional<java.nio.file.Path> findPath(String id, URL manifest, String file) {
        String name = file.startsWith("/") ? file.substring(1) : file;
        if (name.isEmpty() || name.contains("..")) {
            return java.util.Optional.empty();
        }
        String where = manifest.toString();
        String base = where.substring(0, where.length() - "fabric.mod.json".length());
        try {
            if (base.startsWith("file:")) {
                java.nio.file.Path path = java.nio.file.Path.of(java.net.URI.create(base)).resolve(name);
                return java.nio.file.Files.exists(path) ? java.util.Optional.of(path) : java.util.Optional.empty();
            }
            if (base.startsWith("jar:file:") && base.endsWith("!/")) {
                java.nio.file.Path jar = java.nio.file.Path.of(java.net.URI.create(base.substring(4, base.length() - 2)));
                try {
                    java.nio.file.FileSystem fs = JARS.get(jar);
                    if (fs == null) {
                        fs = java.nio.file.FileSystems.newFileSystem(jar);
                        JARS.put(jar, fs);
                    }
                    java.nio.file.Path path = fs.getPath("/" + name);
                    return java.nio.file.Files.exists(path) ? java.util.Optional.of(path) : java.util.Optional.empty();
                } catch (java.nio.file.ProviderNotFoundException | UnsupportedOperationException e) {
                    // No zip file system in this Java: a copy of the file below.
                }
            }
            byte[] bytes;
            try (java.io.InputStream in = new URL(base + name).openStream()) {
                bytes = in.readAllBytes();
            } catch (IOException e) {
                return java.util.Optional.empty();
            }
            if (copies == null) {
                copies = java.nio.file.Files.createTempDirectory("kiln-mod-files");
                copies.toFile().deleteOnExit();
            }
            java.nio.file.Path copy = copies.resolve(id).resolve(name);
            java.nio.file.Files.createDirectories(copy.getParent());
            java.nio.file.Files.write(copy, bytes);
            copy.toFile().deleteOnExit();
            return java.util.Optional.of(copy);
        } catch (IOException | RuntimeException e) {
            Host.send("log", "Kiln can't find " + file + " of the mod " + id + ": " + e);
            return java.util.Optional.empty();
        }
    }
}
