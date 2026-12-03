// Kiln's stand-in (moved out of kiln/java-gen, D-305): the generated members, and a zip pack's supplier that keeps its
// file, so a mod's own pack source (Global Packs) says where its packs are in Kiln's run before the game.

package net.minecraft.server.packs;

public class FilePackResources extends AbstractPackMetadataResources implements PackResources {
    public static final org.slf4j.Logger LOGGER = null;
    /** As the game's (D-328): a zip pack is named by its location; Kiln makes none itself, a mod's mixins name it. */
    @Override
    public String packId() { return location() == null ? "" : location().id(); }
    @Override
    public PackLocationInfo location() { return super.location(); }
    public net.minecraft.server.packs.FilePackResources.SharedZipFileAccess zipFileAccess;
    private static java.lang.String getPathFromLocation(net.minecraft.server.packs.PackType p0, net.minecraft.resources.Identifier p1) { kiln.Missing.called("net.minecraft.server.packs.FilePackResources.getPathFromLocation"); return null; }
    @Override
    public void close() { kiln.Missing.called("net.minecraft.server.packs.FilePackResources.close"); }
    protected FilePackResources() {  }
    public static class SharedZipFileAccess implements java.lang.AutoCloseable {
        public java.io.File file;
        public java.util.zip.ZipFile getOrCreateZipFile() { kiln.Missing.called("net.minecraft.server.packs.FilePackResources.SharedZipFileAccess.getOrCreateZipFile"); return null; }
        public void close() { kiln.Missing.called("net.minecraft.server.packs.FilePackResources.SharedZipFileAccess.close"); }
        protected SharedZipFileAccess() {  }
    }
    public static class FileResourcesSupplier implements net.minecraft.server.packs.repository.Pack.ResourcesSupplier {
        public java.io.File content;
        public FileResourcesSupplier(java.nio.file.Path p0) { this.content = p0 == null ? null : p0.toFile(); }
        public FileResourcesSupplier(java.io.File p0) { this.content = p0; }
        /** Kiln's own: the zip this supplier opens. */
        public java.nio.file.Path kiln$path() { return content == null ? null : content.toPath(); }
        public net.minecraft.server.packs.PackMetadataResources openMetadata(net.minecraft.server.packs.PackLocationInfo p0) { kiln.Missing.called("net.minecraft.server.packs.FilePackResources.FileResourcesSupplier.openMetadata"); return null; }
        public java.util.stream.Stream<net.minecraft.server.packs.PackResources> openResources(net.minecraft.server.packs.PackLocationInfo p0, net.minecraft.server.packs.repository.Pack.Metadata p1) { kiln.Missing.called("net.minecraft.server.packs.FilePackResources.FileResourcesSupplier.openResources"); return null; }
        protected FileResourcesSupplier() {  }
    }
}
