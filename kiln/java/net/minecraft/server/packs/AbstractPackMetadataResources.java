package net.minecraft.server.packs;

/**
 * Kiln's stand-in for {@code AbstractPackMetadataResources}: a pack that knows where it is (D-328, written by hand: the
 * generated one forgot its location). Its {@code pack.mcmeta} sections are read as {@link PackResources} reads them.
 */
public abstract class AbstractPackMetadataResources implements PackMetadataResources {
    private final PackLocationInfo location;

    protected AbstractPackMetadataResources(PackLocationInfo location) {
        this.location = location;
    }

    protected AbstractPackMetadataResources() {
        this(null);
    }

    @Override
    public PackLocationInfo location() {
        return location;
    }
}
