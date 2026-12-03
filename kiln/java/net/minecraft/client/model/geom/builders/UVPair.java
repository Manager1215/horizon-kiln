package net.minecraft.client.model.geom.builders;

/** Kiln's stand-in for the game's {@code UVPair} (D-309): a texture coordinate, and its two floats packed in a long. */
public record UVPair(float u, float v) {
    public static long pack(float u, float v) {
        return (long) Float.floatToIntBits(u) << 32 | Float.floatToIntBits(v) & 0xFFFFFFFFL;
    }

    public static float unpackU(long packed) {
        return Float.intBitsToFloat((int) (packed >>> 32));
    }

    public static float unpackV(long packed) {
        return Float.intBitsToFloat((int) packed);
    }

    @Override
    public String toString() {
        return "(" + u + "," + v + ")";
    }
}
