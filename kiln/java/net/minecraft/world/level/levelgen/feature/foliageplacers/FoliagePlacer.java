package net.minecraft.world.level.levelgen.feature.foliageplacers;

public abstract class FoliagePlacer {
    protected final net.minecraft.util.valueproviders.IntProvider radius;
    protected final net.minecraft.util.valueproviders.IntProvider offset;

    public FoliagePlacer(net.minecraft.util.valueproviders.IntProvider radius, net.minecraft.util.valueproviders.IntProvider offset) {
        this.radius = radius;
        this.offset = offset;
    }

    /**
     * The codec part a placer's codec starts with (radius and offset), which a mod's placer calls through its own
     * class, so the generator never saw it (Lithostitched's, D-263). Kiln's codecs read nothing: the world is Horizon's.
     */
    protected static <P extends FoliagePlacer> com.mojang.datafixers.Products.P2<com.mojang.serialization.codecs.RecordCodecBuilder.Mu<P>,
            net.minecraft.util.valueproviders.IntProvider, net.minecraft.util.valueproviders.IntProvider> foliagePlacerParts(
            com.mojang.serialization.codecs.RecordCodecBuilder.Instance<P> instance) {
        return instance.group(
                kiln.Constants.<net.minecraft.util.valueproviders.IntProvider>codec("net.minecraft.world.level.levelgen.feature.foliageplacers.FoliagePlacer.radius")
                        .fieldOf("radius").forGetter(p -> p.radius),
                kiln.Constants.<net.minecraft.util.valueproviders.IntProvider>codec("net.minecraft.world.level.levelgen.feature.foliageplacers.FoliagePlacer.offset")
                        .fieldOf("offset").forGetter(p -> p.offset));
    }

    protected void placeLeavesRow(net.minecraft.world.level.WorldGenLevel p0, net.minecraft.world.level.levelgen.feature.foliageplacers.FoliagePlacer.FoliageSetter p1, net.minecraft.util.RandomSource p2, net.minecraft.world.level.levelgen.feature.TreeFeature p3, net.minecraft.core.BlockPos p4, int p5, int p6, boolean p7) { kiln.Missing.called("net.minecraft.world.level.levelgen.feature.foliageplacers.FoliagePlacer.placeLeavesRow"); }

    protected FoliagePlacer() {
        this.radius = null;
        this.offset = null;
    }
    public static interface FoliageSetter {
        void set(net.minecraft.core.BlockPos p0, net.minecraft.world.level.block.state.BlockState p1);
        boolean isSet(net.minecraft.core.BlockPos p0);
    }
    public static record FoliageAttachment(net.minecraft.core.BlockPos pos, int radiusOffsetXZ, int foliageHeightOffset, int sizeX, int sizeZ) {
        public FoliageAttachment(net.minecraft.core.BlockPos p0, int p1, boolean p2) { this(p0, p1, (int) 0, (int) 0, (int) 0); }
        public FoliageAttachment(net.minecraft.core.BlockPos p0, int p1, int p2, int p3) { this(p0, p1, p2, p3, (int) 0); }
        public boolean doubleTrunk() { kiln.Missing.called("net.minecraft.world.level.levelgen.feature.foliageplacers.FoliagePlacer.FoliageAttachment.doubleTrunk"); return false; }
    }
}
