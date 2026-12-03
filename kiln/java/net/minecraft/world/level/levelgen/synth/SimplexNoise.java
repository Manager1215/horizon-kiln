package net.minecraft.world.level.levelgen.synth;

/**
 * Kiln's stand-in for {@code SimplexNoise}: Ken Perlin's simplex noise in two and three dimensions, as Stefan
 * Gustavson's public description computes it, over a permutation shuffled from the random source, offset by it unless
 * asked for none. Smooth noise in about -1 to 1, not the game's own numbers: Ambient Environment's colours vary by
 * position as the game's do, not at the same places (D-304).
 */
public class SimplexNoise extends GradientNoise {
    private static final int[][] GRADIENTS = {
        {1, 1, 0}, {-1, 1, 0}, {1, -1, 0}, {-1, -1, 0}, {1, 0, 1}, {-1, 0, 1}, {1, 0, -1}, {-1, 0, -1},
        {0, 1, 1}, {0, -1, 1}, {0, 1, -1}, {0, -1, -1}, {1, 1, 0}, {0, -1, 1}, {-1, 1, 0}, {0, -1, -1}
    };
    private static final double F2 = 0.5 * (Math.sqrt(3.0) - 1.0);
    private static final double G2 = (3.0 - Math.sqrt(3.0)) / 6.0;
    private final int[] p = new int[512];
    private final double ox;
    private final double oy;
    private final double oz;

    public SimplexNoise(net.minecraft.util.RandomSource random) {
        this(random, false);
    }

    public SimplexNoise(net.minecraft.util.RandomSource random, boolean noOffset) {
        super(random);
        double range = noOffset ? 0.0 : 256.0;
        ox = random.nextDouble() * range;
        oy = random.nextDouble() * range;
        oz = random.nextDouble() * range;
        int[] perm = new int[256];
        for (int i = 0; i < 256; i++) {
            perm[i] = i;
        }
        for (int i = 0; i < 256; i++) {
            int j = random.nextInt(256 - i) + i;
            int t = perm[i];
            perm[i] = perm[j];
            perm[j] = t;
        }
        for (int i = 0; i < 512; i++) {
            p[i] = perm[i & 255];
        }
    }

    protected SimplexNoise() {
        this(new net.minecraft.world.level.levelgen.XoroshiroRandomSource(0L), true);
    }

    public net.minecraft.util.Interval range() { kiln.Missing.called("net.minecraft.world.level.levelgen.synth.SimplexNoise.range"); return null; }

    private static double corner(int[] g, double x, double y, double z) {
        double t = 0.6 - x * x - y * y - z * z;
        if (t < 0) {
            return 0;
        }
        t *= t;
        return t * t * (g[0] * x + g[1] * y + g[2] * z);
    }

    public float get(double x, double z) {
        x += ox;
        z += oz;
        double s = (x + z) * F2;
        int i = (int) Math.floor(x + s);
        int j = (int) Math.floor(z + s);
        double t = (i + j) * G2;
        double x0 = x - (i - t);
        double y0 = z - (j - t);
        int i1 = x0 > y0 ? 1 : 0;
        int j1 = 1 - i1;
        double x1 = x0 - i1 + G2;
        double y1 = y0 - j1 + G2;
        double x2 = x0 - 1.0 + 2.0 * G2;
        double y2 = y0 - 1.0 + 2.0 * G2;
        int ii = i & 255;
        int jj = j & 255;
        double n = corner2(p[ii + p[jj]], x0, y0)
                + corner2(p[ii + i1 + p[jj + j1]], x1, y1)
                + corner2(p[ii + 1 + p[jj + 1]], x2, y2);
        return (float) (70.0 * n);
    }

    private static double corner2(int hash, double x, double y) {
        double t = 0.5 - x * x - y * y;
        if (t < 0) {
            return 0;
        }
        int[] g = GRADIENTS[hash & 15];
        t *= t;
        return t * t * (g[0] * x + g[1] * y);
    }

    public float get(double x, double y, double z) {
        x += ox;
        y += oy;
        z += oz;
        double s = (x + y + z) / 3.0;
        int i = (int) Math.floor(x + s);
        int j = (int) Math.floor(y + s);
        int k = (int) Math.floor(z + s);
        double g3 = 1.0 / 6.0;
        double t = (i + j + k) * g3;
        double x0 = x - (i - t);
        double y0 = y - (j - t);
        double z0 = z - (k - t);
        int i1, j1, k1, i2, j2, k2;
        if (x0 >= y0) {
            if (y0 >= z0) { i1 = 1; j1 = 0; k1 = 0; i2 = 1; j2 = 1; k2 = 0; }
            else if (x0 >= z0) { i1 = 1; j1 = 0; k1 = 0; i2 = 1; j2 = 0; k2 = 1; }
            else { i1 = 0; j1 = 0; k1 = 1; i2 = 1; j2 = 0; k2 = 1; }
        } else {
            if (y0 < z0) { i1 = 0; j1 = 0; k1 = 1; i2 = 0; j2 = 1; k2 = 1; }
            else if (x0 < z0) { i1 = 0; j1 = 1; k1 = 0; i2 = 0; j2 = 1; k2 = 1; }
            else { i1 = 0; j1 = 1; k1 = 0; i2 = 1; j2 = 1; k2 = 0; }
        }
        int ii = i & 255;
        int jj = j & 255;
        int kk = k & 255;
        double n = corner(GRADIENTS[p[ii + p[jj + p[kk]]] & 15], x0, y0, z0)
                + corner(GRADIENTS[p[ii + i1 + p[jj + j1 + p[kk + k1]]] & 15], x0 - i1 + g3, y0 - j1 + g3, z0 - k1 + g3)
                + corner(GRADIENTS[p[ii + i2 + p[jj + j2 + p[kk + k2]]] & 15], x0 - i2 + 2 * g3, y0 - j2 + 2 * g3, z0 - k2 + 2 * g3)
                + corner(GRADIENTS[p[ii + 1 + p[jj + 1 + p[kk + 1]]] & 15], x0 - 0.5, y0 - 0.5, z0 - 0.5);
        return (float) (32.0 * n);
    }
}
