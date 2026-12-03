package net.minecraft.world.level.levelgen.feature.rootplacers;

public abstract class RootPlacer {
    protected final net.minecraft.util.valueproviders.IntProvider trunkOffsetY;
    protected final net.minecraft.core.Holder<net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider> rootProvider;
    protected final java.util.Optional<net.minecraft.world.level.levelgen.feature.rootplacers.AboveRootPlacement> aboveRootPlacement;

    public RootPlacer(net.minecraft.util.valueproviders.IntProvider trunkOffsetY, net.minecraft.core.Holder<net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider> rootProvider, java.util.Optional<net.minecraft.world.level.levelgen.feature.rootplacers.AboveRootPlacement> aboveRootPlacement) {
        this.trunkOffsetY = trunkOffsetY;
        this.rootProvider = rootProvider;
        this.aboveRootPlacement = aboveRootPlacement;
    }

    /** The codec part a root placer's codec starts with, called through a mod's own class (Lithostitched's, D-263). */
    protected static <P extends RootPlacer> com.mojang.datafixers.Products.P3<com.mojang.serialization.codecs.RecordCodecBuilder.Mu<P>,
            net.minecraft.util.valueproviders.IntProvider,
            net.minecraft.core.Holder<net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider>,
            java.util.Optional<net.minecraft.world.level.levelgen.feature.rootplacers.AboveRootPlacement>> rootPlacerParts(
            com.mojang.serialization.codecs.RecordCodecBuilder.Instance<P> instance) {
        return instance.group(
                kiln.Constants.<net.minecraft.util.valueproviders.IntProvider>codec("net.minecraft.world.level.levelgen.feature.rootplacers.RootPlacer.trunk_offset_y")
                        .fieldOf("trunk_offset_y").forGetter(p -> p.trunkOffsetY),
                kiln.Constants.<net.minecraft.core.Holder<net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider>>codec("net.minecraft.world.level.levelgen.feature.rootplacers.RootPlacer.root_provider")
                        .fieldOf("root_provider").forGetter(p -> p.rootProvider),
                kiln.Constants.<net.minecraft.world.level.levelgen.feature.rootplacers.AboveRootPlacement>codec("net.minecraft.world.level.levelgen.feature.rootplacers.RootPlacer.above_root_placement")
                        .optionalFieldOf("above_root_placement").forGetter(p -> p.aboveRootPlacement));
    }

    protected RootPlacer() {
        this(null, null, java.util.Optional.empty());
    }
}
