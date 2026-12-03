package net.minecraft.client.renderer;

import net.minecraft.world.level.ColorResolver;

/**
 * Kiln's stand-in for {@code BiomeColors}: the game's four resolvers, a biome's grass colour at the position and its
 * foliage, dry foliage and water colours. Horizon tints blocks in Rust; a mod that puts resolvers of its own here
 * (Ambient Environment, through an accessor) is asked by {@code kiln.Tints} for each block column Horizon's mesher
 * meets, and its answers tint them through horizon-gaps {@code tints} (D-304).
 */
public class BiomeColors {
    public static final ColorResolver GRASS_COLOR_RESOLVER = (biome, x, z) -> biome.getGrassColor(x, z);
    public static final ColorResolver FOLIAGE_COLOR_RESOLVER = (biome, x, z) -> biome.getFoliageColor();
    public static final ColorResolver DRY_FOLIAGE_COLOR_RESOLVER = (biome, x, z) -> biome.getDryFoliageColor();
    public static final ColorResolver WATER_COLOR_RESOLVER = (biome, x, z) -> biome.getWaterColor();
    /** Kiln's own: the game's resolvers, in horizon-gaps {@code tints}' order (grass, foliage, dry foliage, water). */
    private static final ColorResolver[] KILN$GAME = {
        GRASS_COLOR_RESOLVER, FOLIAGE_COLOR_RESOLVER, DRY_FOLIAGE_COLOR_RESOLVER, WATER_COLOR_RESOLVER
    };

    public BiomeColors() {}

    /** The colours at {@code pos}, as the level blends them ({@code getBlockTint}; Visuality's water ripples). */
    public static int getAverageGrassColor(net.minecraft.client.renderer.block.BlockAndTintGetter level,
            net.minecraft.core.BlockPos pos) {
        return level.getBlockTint(pos, kiln$resolver(0));
    }

    public static int getAverageFoliageColor(net.minecraft.client.renderer.block.BlockAndTintGetter level,
            net.minecraft.core.BlockPos pos) {
        return level.getBlockTint(pos, kiln$resolver(1));
    }

    public static int getAverageDryFoliageColor(net.minecraft.client.renderer.block.BlockAndTintGetter level,
            net.minecraft.core.BlockPos pos) {
        return level.getBlockTint(pos, kiln$resolver(2));
    }

    public static int getAverageWaterColor(net.minecraft.client.renderer.block.BlockAndTintGetter level,
            net.minecraft.core.BlockPos pos) {
        return level.getBlockTint(pos, kiln$resolver(3));
    }

    /** Kiln's own: the resolver of a kind now (0 grass, 1 foliage, 2 dry foliage, 3 water). */
    public static ColorResolver kiln$resolver(int kind) {
        return switch (kind) {
            case 0 -> GRASS_COLOR_RESOLVER;
            case 1 -> FOLIAGE_COLOR_RESOLVER;
            case 2 -> DRY_FOLIAGE_COLOR_RESOLVER;
            default -> WATER_COLOR_RESOLVER;
        };
    }

    /** Kiln's own: the kinds whose resolver a mod replaced, one bit each ({@code 1 << kind}). */
    public static int kiln$changed() {
        int mask = 0;
        for (int kind = 0; kind < 4; kind++) {
            if (kiln$resolver(kind) != KILN$GAME[kind]) {
                mask |= 1 << kind;
            }
        }
        return mask;
    }
}
