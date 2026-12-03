package net.minecraft.server.packs;

/**
 * Kiln's stand-in for {@code PackMetadataResources}: what a pack says of itself before its resources are read, where it
 * is, the files at its root, its {@code pack.mcmeta}'s sections. Written by hand (D-328) for the {@code throws} of
 * {@link #getMetadataSection}, which a mod's override declares; {@link PackResources} answers all of it for Kiln's packs.
 */
public interface PackMetadataResources extends AutoCloseable {
    PackLocationInfo location();

    net.minecraft.server.packs.resources.IoSupplier<java.io.InputStream> getRootResource(String... path);

    <T> T getMetadataSection(net.minecraft.server.packs.metadata.MetadataSectionType<T> type) throws java.io.IOException;

    @Override
    void close();
}
