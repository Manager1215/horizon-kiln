// Kiln's stand-in (moved out of kiln/java-gen, D-305): the generated members, and a folder pack's supplier that keeps
// its folder, so a mod's own pack source (Global Packs) says where its packs are in Kiln's run before the game. A folder
// pack a mod makes reads its own files (D-328): its root's, its assets' and data's, its namespaces.

package net.minecraft.server.packs;

public class PathPackResources extends AbstractPackMetadataResources implements PackResources {
    public static final org.slf4j.Logger LOGGER = org.slf4j.LoggerFactory.getLogger("PathPackResources");
    private java.nio.file.Path root;

    public PathPackResources(net.minecraft.server.packs.PackLocationInfo p0, java.nio.file.Path p1) {
        super(p0);
        this.root = p1;
    }

    @Override
    public String packId() {
        return location() == null ? "" : location().id();
    }

    @Override
    public PackLocationInfo location() {
        return super.location();
    }

    /** A file under the folder, by its path's parts; none outside it or where there is none. */
    @Override
    public net.minecraft.server.packs.resources.IoSupplier<java.io.InputStream> getRootResource(java.lang.String... p0) {
        if (root == null) {
            return null;
        }
        java.nio.file.Path file = root;
        for (String part : p0) {
            file = file.resolve(part);
        }
        file = file.normalize();
        return file.startsWith(root.normalize()) ? returnFileIfExists(file) : null;
    }

    /** {@code assets/<namespace>/<path>} (or {@code data/...}) in the folder. */
    @Override
    public net.minecraft.server.packs.resources.IoSupplier<java.io.InputStream> getResource(PackType type,
            net.minecraft.resources.Identifier id) {
        return getRootResource(directory(type), id.getNamespace(), id.getPath());
    }

    /** The namespaces: the folders under {@code assets/} (or {@code data/}). */
    @Override
    public java.util.Set<String> getNamespaces(PackType type) {
        java.util.Set<String> out = new java.util.HashSet<>();
        if (root == null) {
            return out;
        }
        try (java.util.stream.Stream<java.nio.file.Path> in = java.nio.file.Files.list(root.resolve(directory(type)))) {
            in.filter(java.nio.file.Files::isDirectory).forEach(p -> out.add(p.getFileName().toString()));
        } catch (java.io.IOException e) {
            // No such folder: no namespaces.
        }
        return out;
    }

    /** Every file under {@code <assets|data>/<namespace>/<path>/}, by its id. */
    @Override
    public void listResources(PackType type, String namespace, String path, PackResources.ResourceOutput output) {
        if (root == null) {
            return;
        }
        java.nio.file.Path base = root.resolve(directory(type)).resolve(namespace);
        java.nio.file.Path top = base.resolve(path).normalize();
        if (!top.startsWith(base) || !java.nio.file.Files.isDirectory(top)) {
            return;
        }
        try (java.util.stream.Stream<java.nio.file.Path> in = java.nio.file.Files.walk(top)) {
            in.filter(java.nio.file.Files::isRegularFile).sorted().forEach(file -> {
                net.minecraft.resources.Identifier id = net.minecraft.resources.Identifier.tryBuild(namespace,
                        base.relativize(file).toString().replace(java.io.File.separatorChar, '/'));
                if (id != null) {
                    output.accept(id, net.minecraft.server.packs.resources.IoSupplier.create(file));
                }
            });
        } catch (java.io.IOException e) {
            LOGGER.warn("Couldn't list {} of pack {}: {}", top, packId(), e.toString());
        }
    }

    private static String directory(PackType type) {
        return type == PackType.SERVER_DATA ? "data" : "assets";
    }

    public static boolean validatePath(java.nio.file.Path p0) { kiln.Missing.called("net.minecraft.server.packs.PathPackResources.validatePath"); return false; }
    public static net.minecraft.server.packs.resources.IoSupplier<java.io.InputStream> returnFileIfExists(java.nio.file.Path p0) {
        return java.nio.file.Files.isRegularFile(p0) ? net.minecraft.server.packs.resources.IoSupplier.create(p0) : null;
    }
    @Override
    public void close() {}
    protected PathPackResources() {  }
    public static class PathResourcesSupplier implements net.minecraft.server.packs.repository.Pack.ResourcesSupplier {
        private java.nio.file.Path content;
        public PathResourcesSupplier(java.nio.file.Path p0) { this.content = p0; }
        /** Kiln's own: the folder this supplier opens. */
        public java.nio.file.Path kiln$path() { return content; }
        /** The folder, as a pack to read its {@code pack.mcmeta} from (D-328). */
        public net.minecraft.server.packs.PackMetadataResources openMetadata(net.minecraft.server.packs.PackLocationInfo p0) { return new PathPackResources(p0, content); }
        /** The folder as one pack; its overlays aren't read. */
        public java.util.stream.Stream<net.minecraft.server.packs.PackResources> openResources(net.minecraft.server.packs.PackLocationInfo p0, net.minecraft.server.packs.repository.Pack.Metadata p1) { return java.util.stream.Stream.of(new PathPackResources(p0, content)); }
        protected PathResourcesSupplier() {  }
    }
}
