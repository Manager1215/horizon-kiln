package kiln;

import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.world.level.ColorResolver;
import net.minecraft.world.level.biome.Biome;

/**
 * The mods' {@code BiomeColors} resolvers, for Horizon's mesher (D-304). A mod that puts its own resolvers there
 * (Ambient Environment: grass and water darkened by noise over the position) tints blocks by position, which
 * Horizon's mesher can't; horizon-gaps {@code tints} notes the block columns it meets, Kiln's Rust sends each here
 * ({@code tint_column}) with Horizon's colour of each block, and the resolver's answers go back ({@link Back#act}) for
 * the gap to tint the column with. Which kinds a mod changed goes with each tick ({@link #kinds}).
 */
public final class Tints {
    /** A colour for a block the mesher didn't meet, by kind, when none of its column's is known: the plains'. */
    private static final int[] PLAINS = {0x91BD59, 0x77AB2F, 0xA0A69C, 0x3F76E4};
    private static boolean failed;

    private Tints() {}

    /** The kinds whose resolver a mod replaced, one bit each: 1 grass, 2 foliage, 4 dry foliage, 8 water. */
    static int kinds() {
        return BiomeColors.kiln$changed();
    }

    /**
     * A column to answer: its kind, chunk x and z, and Horizon's colour of each of its 256 blocks ({@code z * 16 +
     * x}) as hex joined by {@code ,}, {@code -} for one the mesher didn't meet. The answer: {@code tint_column
     * "<kind> <x> <z> <Horizon's 256> <the resolver's 256>"}.
     */
    static void ask(String kindText, String xText, String zText, String baseText) {
        int kind;
        int cx;
        int cz;
        try {
            kind = Integer.parseInt(kindText);
            cx = Integer.parseInt(xText);
            cz = Integer.parseInt(zText);
        } catch (NumberFormatException e) {
            return;
        }
        if (kind < 0 || kind > 3) {
            return;
        }
        int[] base = colours(baseText, kind);
        int[] tint = answer(BiomeColors.kiln$resolver(kind), kind, cx, cz, base);
        Back.act("tint_column", kind + " " + cx + " " + cz + " " + hex(base) + " " + hex(tint));
    }

    /** Horizon's colours of a column's blocks; one it didn't meet takes the first it met, or the plains'. */
    public static int[] colours(String text, int kind) {
        String[] parts = text.split(",", -1);
        int[] out = new int[256];
        int known = -1;
        for (int i = 0; i < 256; i++) {
            out[i] = -1;
            if (i < parts.length && !parts[i].isEmpty() && !"-".equals(parts[i])) {
                try {
                    out[i] = Integer.parseInt(parts[i], 16) & 0xFFFFFF;
                    if (known < 0) {
                        known = out[i];
                    }
                } catch (NumberFormatException e) {
                    // left unknown
                }
            }
        }
        int fill = known >= 0 ? known : PLAINS[kind];
        for (int i = 0; i < 256; i++) {
            if (out[i] < 0) {
                out[i] = fill;
            }
        }
        return out;
    }

    /**
     * The resolver's colour of each block of chunk ({@code cx}, {@code cz}), asked with a biome of Horizon's colour
     * there at the block's x and z, as {@code ClientLevel.calculateBlockTint} asks it.
     */
    public static int[] answer(ColorResolver resolver, int kind, int cx, int cz, int[] base) {
        int[] out = new int[256];
        for (int i = 0; i < 256; i++) {
            int c = base[i];
            Biome biome = Biome.kiln$colored(kind == 0 ? c : PLAINS[0], kind == 1 ? c : PLAINS[1],
                    kind == 2 ? c : PLAINS[2], kind == 3 ? c : PLAINS[3]);
            try {
                out[i] = resolver.getColor(biome, cx * 16 + (i & 15), cz * 16 + (i >> 4)) & 0xFFFFFF;
            } catch (Throwable t) {
                if (!failed) {
                    failed = true;
                    System.err.println("[Kiln] A mod's biome colour resolver failed, Horizon's colours stay: " + t);
                }
                out[i] = c;
            }
        }
        return out;
    }

    private static String hex(int[] colours) {
        StringBuilder out = new StringBuilder(colours.length * 7);
        for (int i = 0; i < colours.length; i++) {
            if (i > 0) {
                out.append(',');
            }
            out.append(Integer.toHexString(colours[i]));
        }
        return out.toString();
    }
}
