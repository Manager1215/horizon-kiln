package net.minecraft.world.level.levelgen;

/**
 * Kiln's stand-in for {@code WorldGenSettings}: a world's options and dimensions, as the game's. The server's
 * ({@code MinecraftServer.getWorldGenSettings}) holds options with seed 0 and no dimensions Kiln knows (D-319).
 */
public class WorldGenSettings extends net.minecraft.world.level.saveddata.SavedData {
    public static final net.minecraft.world.level.saveddata.SavedDataType<net.minecraft.world.level.levelgen.WorldGenSettings> TYPE = new net.minecraft.world.level.saveddata.SavedDataType<>((net.minecraft.resources.Identifier) null, (java.util.function.Supplier) null, kiln.Constants.codec("net.minecraft.world.level.saveddata.SavedDataType.codec"), (net.minecraft.util.datafix.DataFixTypes) null);
    private WorldOptions options;
    private net.minecraft.world.level.levelgen.WorldDimensions dimensions;

    public WorldGenSettings(WorldOptions options, net.minecraft.world.level.levelgen.WorldDimensions dimensions) {
        super();
        this.options = options;
        this.dimensions = dimensions;
    }

    protected WorldGenSettings() {
        this(new WorldOptions(0L, true, false), null);
    }

    public WorldOptions options() {
        return options;
    }

    public net.minecraft.world.level.levelgen.WorldDimensions dimensions() {
        return dimensions;
    }
}
