package net.minecraft.client.model.geom;

/**
 * Kiln's stand-in for the game's {@code PartPose} (D-309): a model part's place, turn and scale, as the game's. Plain
 * data, so mods that build their models' layer definitions at start get the poses they asked for.
 */
public record PartPose(float x, float y, float z, float xRot, float yRot, float zRot, float xScale, float yScale,
        float zScale) {
    public static final PartPose ZERO = offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);

    public static PartPose offset(float x, float y, float z) {
        return offsetAndRotation(x, y, z, 0.0F, 0.0F, 0.0F);
    }

    public static PartPose rotation(float xRot, float yRot, float zRot) {
        return offsetAndRotation(0.0F, 0.0F, 0.0F, xRot, yRot, zRot);
    }

    public static PartPose offsetAndRotation(float x, float y, float z, float xRot, float yRot, float zRot) {
        return new PartPose(x, y, z, xRot, yRot, zRot, 1.0F, 1.0F, 1.0F);
    }

    public PartPose translated(float dx, float dy, float dz) {
        return new PartPose(x + dx, y + dy, z + dz, xRot, yRot, zRot, xScale, yScale, zScale);
    }

    public PartPose withScale(float scale) {
        return new PartPose(x, y, z, xRot, yRot, zRot, scale, scale, scale);
    }

    public PartPose scaled(float scale) {
        return scale == 1.0F ? this : scaled(scale, scale, scale);
    }

    public PartPose scaled(float sx, float sy, float sz) {
        return new PartPose(x * sx, y * sy, z * sz, xRot, yRot, zRot, xScale * sx, yScale * sy, zScale * sz);
    }
}
