package net.minecraft.world.level.levelgen;

import java.util.OptionalLong;

/**
 * Kiln's stand-in for {@code WorldOptions}: a world's seed and its two generation switches, as the game's. Kiln knows
 * no world's seed (Horizon generates the world), so the server's options carry seed 0 (D-319).
 */
public class WorldOptions {
    private final long seed;
    private final boolean generateStructures;
    private final boolean generateBonusChest;

    public WorldOptions(long seed, boolean generateStructures, boolean generateBonusChest) {
        this.seed = seed;
        this.generateStructures = generateStructures;
        this.generateBonusChest = generateBonusChest;
    }

    protected WorldOptions() {
        this(0L, true, false);
    }

    public long seed() {
        return seed;
    }

    public boolean generateStructures() {
        return generateStructures;
    }

    public boolean generateBonusChest() {
        return generateBonusChest;
    }

    public WorldOptions withSeed(OptionalLong seed) {
        return new WorldOptions(seed.orElse(this.seed), generateStructures, generateBonusChest);
    }

    public WorldOptions withStructures(boolean generateStructures) {
        return new WorldOptions(seed, generateStructures, generateBonusChest);
    }

    public WorldOptions withBonusChest(boolean generateBonusChest) {
        return new WorldOptions(seed, generateStructures, generateBonusChest);
    }
}
