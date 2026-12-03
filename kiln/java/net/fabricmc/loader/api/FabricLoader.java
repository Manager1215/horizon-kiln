package net.fabricmc.loader.api;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collection;
import java.util.Optional;
import kiln.Mods;
import net.fabricmc.api.EnvType;

/**
 * Kiln's stand-in for Fabric Loader's {@code FabricLoader}: where the game is. Kiln's folder
 * ({@code <game folder>/kiln}, the {@code kiln.dir} property) is the mods' game folder; their config is in
 * its {@code config} folder.
 */
public interface FabricLoader {
    static FabricLoader getInstance() {
        return Holder.LOADER;
    }

    Path getGameDir();

    Path getConfigDir();

    default File getGameDirectory() {
        return getGameDir().toFile();
    }

    default File getConfigDirectory() {
        return getConfigDir().toFile();
    }

    /** Kiln runs the mods in the game's window: the client. */
    default EnvType getEnvironmentType() {
        return EnvType.CLIENT;
    }

    default boolean isDevelopmentEnvironment() {
        return false;
    }

    /** The mods on Java's class path, from their fabric.mod.json: Kiln's own stand-ins aren't among them. */
    default Collection<ModContainer> getAllMods() {
        return Mods.all();
    }

    /** The mod of that id, else the one whose fabric.mod.json {@code provides} it, as Fabric finds them (D-253). */
    default Optional<ModContainer> getModContainer(String id) {
        Optional<ModContainer> own = Mods.all().stream().filter(m -> m.getMetadata().getId().equals(id)).findFirst();
        return own.isPresent() ? own
                : Mods.all().stream().filter(m -> m.getMetadata().getProvides().contains(id)).findFirst();
    }

    /** The game's version as its launcher names it: Kiln runs 26.3 (Veinminer reads it as it starts, D-253). */
    default String getRawGameVersion() {
        return net.minecraft.SharedConstants.getCurrentVersion().id();
    }

    default boolean isModLoaded(String id) {
        return getModContainer(id).isPresent();
    }

    /** The entrypoints of {@code key} that are a {@code type} ({@link #getEntrypointContainers}). */
    default <T> java.util.List<T> getEntrypoints(String key, Class<T> type) {
        return kiln.Loader.containers(key).stream().map(c -> c.getEntrypoint()).filter(type::isInstance).map(type::cast)
                .toList();
    }

    /**
     * The entrypoints of {@code key} that are a {@code type}, with the mods they are of: {@code main} and {@code
     * client} as they ran, a mod's own kind (JEI's plugins) made when first asked for ({@link kiln.Loader#containers}).
     */
    @SuppressWarnings("unchecked")
    default <T> java.util.List<net.fabricmc.loader.api.entrypoint.EntrypointContainer<T>> getEntrypointContainers(String key,
            Class<T> type) {
        java.util.List<net.fabricmc.loader.api.entrypoint.EntrypointContainer<T>> found = new java.util.ArrayList<>();
        for (net.fabricmc.loader.api.entrypoint.EntrypointContainer<Object> c : kiln.Loader.containers(key)) {
            if (type.isInstance(c.getEntrypoint())) {
                found.add((net.fabricmc.loader.api.entrypoint.EntrypointContainer<T>) (Object) c);
            } else {
                kiln.Native.log("the " + key + " entrypoint " + c.getDefinition() + " isn't a " + type.getName());
            }
        }
        return found;
    }

    default <T> void invokeEntrypoints(String key, Class<T> type, java.util.function.Consumer<? super T> invoker) {
        for (net.fabricmc.loader.api.entrypoint.EntrypointContainer<T> c : getEntrypointContainers(key, type)) {
            invoker.accept(c.getEntrypoint());
        }
    }

    final class Holder {
        private static final Path GAME = Path.of(System.getProperty("kiln.dir", "."));
        private static final FabricLoader LOADER = new FabricLoader() {
            @Override
            public Path getGameDir() {
                return GAME;
            }

            /** Made when first asked for, as Fabric makes it at start: mods write into it without checking. */
            @Override
            public Path getConfigDir() {
                Path config = GAME.resolve("config");
                try {
                    Files.createDirectories(config);
                } catch (IOException e) {
                    // The mod's own write fails and says why.
                }
                return config;
            }
        };

        private static final net.fabricmc.loader.api.ObjectShare SHARE = new net.fabricmc.loader.api.ObjectShare() {
            private final java.util.Map<String, Object> values = new java.util.HashMap<>();
            private final java.util.Map<String, java.util.List<java.util.function.BiConsumer<String, Object>>> waiting =
                    new java.util.HashMap<>();

            @Override
            public synchronized Object get(String key) {
                return values.get(key);
            }

            @Override
            public void whenAvailable(String key, java.util.function.BiConsumer<String, Object> consumer) {
                Object value;
                synchronized (this) {
                    value = values.get(key);
                    if (value == null) {
                        waiting.computeIfAbsent(key, k -> new java.util.ArrayList<>()).add(consumer);
                        return;
                    }
                }
                consumer.accept(key, value);
            }

            @Override
            public Object put(String key, Object value) {
                Object old;
                java.util.List<java.util.function.BiConsumer<String, Object>> told;
                synchronized (this) {
                    old = values.put(key, java.util.Objects.requireNonNull(value, "value"));
                    told = waiting.remove(key);
                }
                if (told != null) {
                    told.forEach(c -> c.accept(key, value));
                }
                return old;
            }

            @Override
            public Object putIfAbsent(String key, Object value) {
                synchronized (this) {
                    Object old = values.get(key);
                    if (old != null) {
                        return old;
                    }
                }
                put(key, value);
                return null;
            }

            @Override
            public synchronized Object remove(String key) {
                return values.remove(key);
            }
        };

        private Holder() {}
    }
    /**
     * The game 26.x isn't obfuscated, so there is one namespace, {@code official}, and every name maps to itself
     * (a mod that reads the runtime namespace, Version World Sorter, gets an answer, D-271).
     */
    default net.fabricmc.loader.api.MappingResolver getMappingResolver() {
        return new net.fabricmc.loader.api.MappingResolver() {
            @Override
            public java.util.Collection<String> getNamespaces() {
                return java.util.List.of("official");
            }

            @Override
            public String getCurrentRuntimeNamespace() {
                return "official";
            }

            @Override
            public String mapClassName(String namespace, String className) {
                return className;
            }

            @Override
            public String unmapClassName(String namespace, String className) {
                return className;
            }

            @Override
            public String mapFieldName(String namespace, String owner, String name, String descriptor) {
                return name;
            }

            @Override
            public String mapMethodName(String namespace, String owner, String name, String descriptor) {
                return name;
            }
        };
    }

    /** The game's launch arguments: none (Kiln's game is started by Horizon; FrozenLib reads them for "run/data", D-272). */
    default java.lang.String[] getLaunchArguments(boolean sanitize) {
        return new java.lang.String[0];
    }

    /**
     * The mods' shared objects by key ({@code namespace:name}), one store for all as Fabric's (D-313): {@code
     * whenAvailable} runs at once for a key that is there, else when it is put.
     */
    default net.fabricmc.loader.api.ObjectShare getObjectShare() {
        return Holder.SHARE;
    }

    /** The game's own object, as Fabric's: Kiln runs the mods in the window, so the client's {@code Minecraft} (D-313). */
    default java.lang.Object getGameInstance() {
        return net.minecraft.client.Minecraft.getInstance();
    }
}
