package net.minecraft.world.level.levelgen;

/**
 * Kiln's stand-in for {@code WorldgenRandom}: the bits of the random source it wraps, as the game's ({@code next}
 * takes the top bits of the source's {@code nextInt}), with {@code java.util.Random}'s ways from bits to numbers.
 * Ambient Environment's noise draws from it (D-304); the feature seeds are not Kiln's.
 */
public class WorldgenRandom extends net.minecraft.world.level.levelgen.LegacyRandomSource {
    private final net.minecraft.util.RandomSource randomSource;

    public WorldgenRandom(net.minecraft.util.RandomSource randomSource) {
        super();
        this.randomSource = randomSource;
    }

    protected WorldgenRandom() {
        this(new XoroshiroRandomSource(0L));
    }

    @Override
    public int next(int bits) {
        return randomSource.nextInt() >>> 32 - bits;
    }

    public int nextInt() {
        return next(32);
    }

    public int nextInt(int bound) {
        if (bound <= 0) {
            throw new IllegalArgumentException("Bound must be positive");
        }
        if ((bound & -bound) == bound) {
            return (int) ((long) bound * next(31) >> 31);
        }
        int bits;
        int value;
        do {
            bits = next(31);
            value = bits % bound;
        } while (bits - value + (bound - 1) < 0);
        return value;
    }

    public long nextLong() {
        return ((long) next(32) << 32) + next(32);
    }

    public boolean nextBoolean() {
        return next(1) != 0;
    }

    public float nextFloat() {
        return next(24) * 0x1.0p-24f;
    }

    public double nextDouble() {
        return (((long) next(26) << 27) + next(27)) * 0x1.0p-53;
    }

    public void setSeed(long p0) { kiln.Missing.called("net.minecraft.world.level.levelgen.WorldgenRandom.setSeed"); }
    public void setLargeFeatureSeed(long p0, int p1, int p2) { kiln.Missing.called("net.minecraft.world.level.levelgen.WorldgenRandom.setLargeFeatureSeed"); }
    public void setLargeFeatureWithSalt(long p0, int p1, int p2, int p3) { kiln.Missing.called("net.minecraft.world.level.levelgen.WorldgenRandom.setLargeFeatureWithSalt"); }
    public static net.minecraft.util.RandomSource seedSlimeChunk(int p0, int p1, long p2, long p3) { kiln.Missing.called("net.minecraft.world.level.levelgen.WorldgenRandom.seedSlimeChunk"); return kiln.Constants.nothing(net.minecraft.util.RandomSource.class); }
}
