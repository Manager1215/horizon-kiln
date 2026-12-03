package net.fabricmc.fabric.impl.resource.pack;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.resource.v1.pack.ModPackResources;
import net.fabricmc.fabric.api.resource.v1.pack.PackActivationType;
import net.fabricmc.loader.api.ModContainer;
import net.fabricmc.loader.api.metadata.ModMetadata;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.IoSupplier;

/**
 * Kiln's stand-in for Fabric API's {@code ModNioPackResources}: a pack read from a folder of a mod's jar, by its id
 * (D-314). Horizon loads a mod's built-in packs itself; this is what a library that makes such a pack by hand reads
 * through (Cristel Lib's structure packs for Towns and Towers): the pack's id, namespaces and files.
 */
public class ModNioPackResources implements ModPackResources {
    private final String id;
    private final ModContainer mod;
    private final String subPath;
    private final PackType type;
    private final PackActivationType activation;

    private ModNioPackResources(String id, ModContainer mod, String subPath, PackType type,
                                PackActivationType activation) {
        this.id = id;
        this.mod = mod;
        this.subPath = subPath == null ? "" : subPath;
        this.type = type;
        this.activation = activation;
    }

    protected ModNioPackResources() {
        this(null, null, "", null, PackActivationType.NORMAL);
    }

    public static ModNioPackResources create(String id, ModContainer mod, String subPath, PackType type,
                                             PackActivationType activation, boolean modBundled) {
        return new ModNioPackResources(id, mod, subPath, type, activation);
    }

    @Override
    public ModNioPackResources createOverlay(String overlay) {
        return new ModNioPackResources(id, mod, join(subPath, overlay), type, activation);
    }

    @Override
    public ModMetadata getFabricModMetadata() {
        return mod == null ? null : mod.getMetadata();
    }

    @Override
    public String packId() {
        return id;
    }

    private static String join(String a, String b) {
        return a.isEmpty() ? b : b.isEmpty() ? a : a + "/" + b;
    }

    private Path getPath(String file) {
        if (mod == null) {
            return null;
        }
        return mod.findPath(join(subPath, file)).orElse(null);
    }

    @Override
    public IoSupplier<InputStream> getResource(PackType type, Identifier id) {
        Path path = getPath(getFilename(type, id));
        return path != null && Files.isRegularFile(path) ? IoSupplier.create(path) : null;
    }

    @Override
    public Set<String> getNamespaces(PackType type) {
        Set<String> namespaces = new LinkedHashSet<>();
        Path dir = getPath(type.getDirectory());
        if (dir != null && Files.isDirectory(dir)) {
            try (Stream<Path> list = Files.list(dir)) {
                list.filter(Files::isDirectory).forEach(p -> namespaces.add(p.getFileName().toString().replace("/", "")));
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }
        return namespaces;
    }

    @Override
    public void listResources(PackType type, String namespace, String path, ResourceOutput output) {
        Path root = getPath(type.getDirectory() + "/" + namespace);
        if (root == null || !Files.isDirectory(root)) {
            return;
        }
        Path start = root.resolve(path);
        if (!Files.isDirectory(start)) {
            return;
        }
        try (Stream<Path> walk = Files.walk(start)) {
            walk.filter(Files::isRegularFile).forEach(p -> {
                String name = root.relativize(p).toString().replace('\\', '/');
                Identifier id = Identifier.tryBuild(namespace, name);
                if (id != null) {
                    output.accept(id, IoSupplier.create(p));
                }
            });
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static String getFilename(PackType type, Identifier id) {
        return type.getDirectory() + "/" + id.getNamespace() + "/" + id.getPath();
    }

    /** Kiln's own: how the mod asked the pack to be turned on. */
    public PackActivationType kiln$activation() {
        return activation;
    }
}
