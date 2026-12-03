package net.minecraft.server.level;

/**
 * Kiln's stand-in for {@code WorldGenRegion}: the chunks a world generation step works on, names and signatures as
 * the generator made them, and the ones the mods call that the game's interfaces give it (D-315: The Lost Cities'
 * and Distant Horizons' {@code getBiome}, {@code getChunk} by status and by position). Kiln generates no chunk in Java, so each logs.
 */
public class WorldGenRegion {
    public net.minecraft.world.level.chunk.status.ChunkStep generatingStep;
    public int writeRadius;
    public WorldGenRegion(net.minecraft.server.level.ServerLevel p0, net.minecraft.util.StaticCache2D<net.minecraft.server.level.GenerationChunkHolder> p1, net.minecraft.world.level.chunk.status.ChunkStep p2, net.minecraft.world.level.chunk.ChunkAccess p3) {  }
    public net.minecraft.world.level.ChunkPos getCenter() { kiln.Missing.called("net.minecraft.server.level.WorldGenRegion.getCenter"); return new net.minecraft.world.level.ChunkPos((int) 0, (int) 0); }
    public net.minecraft.world.level.chunk.ChunkAccess getChunk(int p0, int p1) { kiln.Missing.called("net.minecraft.server.level.WorldGenRegion.getChunk"); return null; }
    public net.minecraft.world.level.chunk.ChunkAccess getChunk(int p0, int p1, net.minecraft.world.level.chunk.status.ChunkStatus p2, boolean p3) { kiln.Missing.called("net.minecraft.server.level.WorldGenRegion.getChunk"); return null; }
    public boolean hasChunk(int p0, int p1) { kiln.Missing.called("net.minecraft.server.level.WorldGenRegion.hasChunk"); return false; }
    public net.minecraft.world.level.block.state.BlockState getBlockState(net.minecraft.core.BlockPos p0) { kiln.Missing.called("net.minecraft.server.level.WorldGenRegion.getBlockState"); return null; }
    public net.minecraft.world.level.material.FluidState getFluidState(net.minecraft.core.BlockPos p0) { kiln.Missing.called("net.minecraft.server.level.WorldGenRegion.getFluidState"); return null; }
    public net.minecraft.world.level.biome.BiomeManager getBiomeManager() { kiln.Missing.called("net.minecraft.server.level.WorldGenRegion.getBiomeManager"); return null; }
    public net.minecraft.world.level.lighting.LevelLightEngine getLightEngine() { kiln.Missing.called("net.minecraft.server.level.WorldGenRegion.getLightEngine"); return null; }
    public net.minecraft.world.level.block.entity.BlockEntity getBlockEntity(net.minecraft.core.BlockPos p0) { kiln.Missing.called("net.minecraft.server.level.WorldGenRegion.getBlockEntity"); return null; }
    public boolean isWithinWriteZone(net.minecraft.core.BlockPos p0) { kiln.Missing.called("net.minecraft.server.level.WorldGenRegion.isWithinWriteZone"); return false; }
    public net.minecraft.server.level.ServerLevel getLevel() { kiln.Missing.called("net.minecraft.server.level.WorldGenRegion.getLevel"); return null; }
    public net.minecraft.core.RegistryAccess registryAccess() { kiln.Missing.called("net.minecraft.server.level.WorldGenRegion.registryAccess"); return null; }
    public net.minecraft.world.DifficultyInstance getCurrentDifficultyAt(net.minecraft.core.BlockPos p0) { kiln.Missing.called("net.minecraft.server.level.WorldGenRegion.getCurrentDifficultyAt"); return null; }
    public net.minecraft.world.level.chunk.ChunkSource getChunkSource() { kiln.Missing.called("net.minecraft.server.level.WorldGenRegion.getChunkSource"); return null; }
    public long getSeed() { kiln.Missing.called("net.minecraft.server.level.WorldGenRegion.getSeed"); return 0L; }
    public net.minecraft.world.level.chunk.ChunkAccess getChunk(int x, int z, net.minecraft.world.level.chunk.status.ChunkStatus status) {
        return getChunk(x, z, status, true);
    }
    public net.minecraft.world.level.chunk.ChunkAccess getChunk(net.minecraft.core.BlockPos pos) {
        return getChunk(pos.getX() >> 4, pos.getZ() >> 4);
    }
    public net.minecraft.core.Holder<net.minecraft.world.level.biome.Biome> getBiome(net.minecraft.core.BlockPos pos) { kiln.Missing.called("net.minecraft.server.level.WorldGenRegion.getBiome"); return null; }
    protected WorldGenRegion() {  }
}
