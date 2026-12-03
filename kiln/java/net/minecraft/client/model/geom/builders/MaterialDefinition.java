package net.minecraft.client.model.geom.builders;

/** Kiln's stand-in for the game's {@code MaterialDefinition} (D-309): the size of a model's texture. */
public class MaterialDefinition {
    final int xTexSize;
    final int yTexSize;

    public MaterialDefinition(int xTexSize, int yTexSize) {
        this.xTexSize = xTexSize;
        this.yTexSize = yTexSize;
    }

    protected MaterialDefinition() {
        this(64, 32);
    }
}
