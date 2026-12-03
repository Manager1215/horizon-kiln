package net.minecraft.world.level.chunk;

/**
 * Kiln's stand-in for {@code ProtoChunk} (D-343): a chunk being generated. It is a {@link ChunkAccess}, as the game's,
 * so a mod's generator code that hands one to the game's (WorldWeaver's preview chunk export) verifies; generating
 * is Horizon's, and its members are names only.
 */
public class ProtoChunk extends ChunkAccess {
    public ProtoChunk(net.minecraft.world.level.ChunkPos p0, net.minecraft.world.level.chunk.UpgradeData p1, net.minecraft.world.level.LevelHeightAccessor p2, net.minecraft.world.level.chunk.PalettedContainerFactory p3, net.minecraft.world.level.levelgen.blending.BlendingData p4) { super(p0); }
    public ProtoChunk(net.minecraft.world.level.ChunkPos p0, net.minecraft.world.level.chunk.UpgradeData p1, net.minecraft.world.level.chunk.LevelChunkSection[] p2, net.minecraft.world.ticks.ProtoChunkTicks<net.minecraft.world.level.block.Block> p3, net.minecraft.world.ticks.ProtoChunkTicks<net.minecraft.world.level.material.Fluid> p4, net.minecraft.world.level.LevelHeightAccessor p5, net.minecraft.world.level.chunk.PalettedContainerFactory p6, net.minecraft.world.level.levelgen.blending.BlendingData p7) { super(p0); this.sections = p2; }
    public net.minecraft.world.level.block.state.BlockState getBlockState(net.minecraft.core.BlockPos p0) { kiln.Missing.called("net.minecraft.world.level.chunk.ProtoChunk.getBlockState"); return null; }
    public java.util.Map<net.minecraft.core.BlockPos, net.minecraft.world.level.block.entity.BlockEntity> getBlockEntities() { kiln.Missing.called("net.minecraft.world.level.chunk.ProtoChunk.getBlockEntities"); return new java.util.HashMap<>(); }
    public java.util.List<net.minecraft.nbt.CompoundTag> getEntities() { kiln.Missing.called("net.minecraft.world.level.chunk.ProtoChunk.getEntities"); return new java.util.ArrayList<>(); }
    public net.minecraft.world.level.chunk.status.ChunkStatus getPersistedStatus() { kiln.Missing.called("net.minecraft.world.level.chunk.ProtoChunk.getPersistedStatus"); return null; }
    public void setPersistedStatus(net.minecraft.world.level.chunk.status.ChunkStatus p0) { kiln.Missing.called("net.minecraft.world.level.chunk.ProtoChunk.setPersistedStatus"); }
    public net.minecraft.core.Holder<net.minecraft.world.level.biome.Biome> getNoiseBiome(int p0, int p1, int p2) { kiln.Missing.called("net.minecraft.world.level.chunk.ProtoChunk.getNoiseBiome"); return null; }
    public static net.minecraft.core.BlockPos unpackOffsetCoordinates(short p0, int p1, net.minecraft.world.level.ChunkPos p2) { kiln.Missing.called("net.minecraft.world.level.chunk.ProtoChunk.unpackOffsetCoordinates"); return null; }
    public void setLightEngine(net.minecraft.world.level.lighting.LevelLightEngine p0) { kiln.Missing.called("net.minecraft.world.level.chunk.ProtoChunk.setLightEngine"); }
    public net.minecraft.world.level.levelgen.BelowZeroRetrogen getBelowZeroRetrogen() { kiln.Missing.called("net.minecraft.world.level.chunk.ProtoChunk.getBelowZeroRetrogen"); return null; }
    public net.minecraft.world.level.LevelHeightAccessor getHeightAccessorForGeneration() { kiln.Missing.called("net.minecraft.world.level.chunk.ProtoChunk.getHeightAccessorForGeneration"); return null; }
    protected ProtoChunk() { super(null); }

    private LevelChunkSection[] sections = new LevelChunkSection[0];

    /** The sections it was made with; none for a chunk made from a height alone. */
    @Override
    public LevelChunkSection[] getSections() {
        return sections == null ? new LevelChunkSection[0] : sections;
    }

    /** No block entities of its own: generating is Horizon's. */
    @Override
    public net.minecraft.world.level.block.entity.BlockEntity getBlockEntity(net.minecraft.core.BlockPos pos) {
        return null;
    }

    /** No fluids of its own: generating is Horizon's. */
    @Override
    public net.minecraft.world.level.material.FluidState getFluidState(net.minecraft.core.BlockPos pos) {
        return net.minecraft.world.level.material.Fluids.EMPTY.defaultFluidState();
    }

    /** The overworld's lowest section; Kiln's generation chunk keeps no height of its own. */
    @Override
    public int getMinSectionY() {
        return -4;
    }
}
