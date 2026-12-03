package net.minecraft.client.model.geom.builders;

/** Kiln's stand-in for the game's {@code CubeDeformation} (D-309): how much a cube grows on each axis. */
public class CubeDeformation {
    public static final CubeDeformation NONE = new CubeDeformation(0.0F);

    final float growX;
    final float growY;
    final float growZ;

    public CubeDeformation(float growX, float growY, float growZ) {
        this.growX = growX;
        this.growY = growY;
        this.growZ = growZ;
    }

    public CubeDeformation(float grow) {
        this(grow, grow, grow);
    }

    protected CubeDeformation() {
        this(0.0F);
    }

    public CubeDeformation extend(float grow) {
        return new CubeDeformation(growX + grow, growY + grow, growZ + grow);
    }

    public CubeDeformation extend(float x, float y, float z) {
        return new CubeDeformation(growX + x, growY + y, growZ + z);
    }
}
