package net.minecraft.server.packs.repository;

/**
 * Kiln's stand-in for {@code Pack} (moved out of kiln/java-gen, D-305): a pack's place, its resources' supplier and
 * how it is selected, as a mod's own pack source makes one (Global Packs, in Kiln's run before the game). Horizon reads
 * the packs themselves; this keeps what a source gives, so Kiln can say where the pack is and whether it is required.
 * Its metadata isn't read: {@link #readMetaAndCreate} only asks that the pack has a {@code pack.mcmeta}.
 */
public class Pack {
    public net.minecraft.server.packs.PackLocationInfo location;
    public net.minecraft.server.packs.repository.Pack.ResourcesSupplier resources;
    public net.minecraft.server.packs.repository.Pack.Metadata metadata;
    public net.minecraft.server.packs.PackSelectionConfig selectionConfig;

    /** A pack whose folder or zip has a {@code pack.mcmeta}; null otherwise, as the game gives none without one. */
    public static net.minecraft.server.packs.repository.Pack readMetaAndCreate(net.minecraft.server.packs.PackLocationInfo p0, net.minecraft.server.packs.repository.Pack.ResourcesSupplier p1, net.minecraft.server.packs.PackType p2, net.minecraft.server.packs.PackSelectionConfig p3) {
        java.nio.file.Path path = kiln$path(p1);
        if (path != null && !kiln$hasMeta(path)) {
            return null;
        }
        return new Pack(p0, p1, null, p3);
    }

    public Pack(net.minecraft.server.packs.PackLocationInfo p0, net.minecraft.server.packs.repository.Pack.ResourcesSupplier p1, net.minecraft.server.packs.repository.Pack.Metadata p2, net.minecraft.server.packs.PackSelectionConfig p3) {
        this.location = p0;
        this.resources = p1;
        this.metadata = p2;
        this.selectionConfig = p3;
    }

    public static net.minecraft.server.packs.repository.Pack.Metadata readPackMetadata(net.minecraft.server.packs.PackLocationInfo p0, net.minecraft.server.packs.repository.Pack.ResourcesSupplier p1, net.minecraft.server.packs.metadata.pack.PackFormat p2, net.minecraft.server.packs.PackType p3) { kiln.Missing.called("net.minecraft.server.packs.repository.Pack.readPackMetadata"); return new net.minecraft.server.packs.repository.Pack.Metadata((net.minecraft.network.chat.Component) null, (net.minecraft.server.packs.repository.PackCompatibility) null, (net.minecraft.world.flag.FeatureFlagSet) null, (java.util.List) null); }
    public net.minecraft.server.packs.PackLocationInfo location() { return location; }
    public net.minecraft.network.chat.Component getTitle() { return location == null ? null : location.title(); }
    public net.minecraft.network.chat.Component getDescription() { return metadata == null ? null : metadata.description(); }
    public net.minecraft.server.packs.repository.PackCompatibility getCompatibility() { return metadata == null ? null : metadata.compatibility(); }
    public net.minecraft.world.flag.FeatureFlagSet getRequestedFeatures() { return metadata == null ? null : metadata.requestedFeatures(); }
    public java.util.stream.Stream<net.minecraft.server.packs.PackResources> open() { kiln.Missing.called("net.minecraft.server.packs.repository.Pack.open"); return null; }
    public java.lang.String getId() { return location == null ? null : location.id(); }
    public net.minecraft.server.packs.PackSelectionConfig selectionConfig() { return selectionConfig; }
    public boolean isRequired() { return selectionConfig != null && selectionConfig.required(); }
    public boolean isFixedPosition() { return selectionConfig != null && selectionConfig.fixedPosition(); }
    public net.minecraft.server.packs.repository.Pack.Position getDefaultPosition() { return selectionConfig == null ? null : selectionConfig.defaultPosition(); }
    public net.minecraft.server.packs.repository.PackSource getPackSource() { return location == null ? null : location.source(); }
    protected Pack() {  }

    /** Kiln's own: the folder or zip a supplier opens, when it is one of the game's two (null for another). */
    public static java.nio.file.Path kiln$path(net.minecraft.server.packs.repository.Pack.ResourcesSupplier resources) {
        if (resources instanceof net.minecraft.server.packs.PathPackResources.PathResourcesSupplier folder) {
            return folder.kiln$path();
        }
        if (resources instanceof net.minecraft.server.packs.FilePackResources.FileResourcesSupplier zip) {
            return zip.kiln$path();
        }
        return null;
    }

    /** Kiln's own: whether a pack's folder or zip has a {@code pack.mcmeta} at its root. */
    public static boolean kiln$hasMeta(java.nio.file.Path path) {
        if (java.nio.file.Files.isDirectory(path)) {
            return java.nio.file.Files.isRegularFile(path.resolve("pack.mcmeta"));
        }
        try (java.util.zip.ZipFile zip = new java.util.zip.ZipFile(path.toFile())) {
            return zip.getEntry("pack.mcmeta") != null;
        } catch (java.io.IOException e) {
            return false;
        }
    }

    public static interface ResourcesSupplier {
        net.minecraft.server.packs.PackMetadataResources openMetadata(net.minecraft.server.packs.PackLocationInfo p0);
        java.util.stream.Stream<net.minecraft.server.packs.PackResources> openResources(net.minecraft.server.packs.PackLocationInfo p0, net.minecraft.server.packs.repository.Pack.Metadata p1);
    }
    public static record Metadata(net.minecraft.network.chat.Component description, net.minecraft.server.packs.repository.PackCompatibility compatibility, net.minecraft.world.flag.FeatureFlagSet requestedFeatures, java.util.List<java.lang.String> overlays) {
    }
    public static enum Position {
        TOP, BOTTOM;
        public <T> int insert(java.util.List<T> p0, T p1, java.util.function.Function<T, net.minecraft.server.packs.PackSelectionConfig> p2, boolean p3) { kiln.Missing.called("net.minecraft.server.packs.repository.Pack.Position.insert"); return 0; }
    }
}
