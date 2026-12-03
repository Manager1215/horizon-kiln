package net.minecraft.client.model.geom.builders;

import java.util.Set;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.core.Direction;

/** Kiln's stand-in for the game's {@code CubeDefinition} (D-309): one box of a model part, before it is baked. */
public class CubeDefinition {
    final String comment;
    final float texCoordU;
    final float texCoordV;
    final float originX;
    final float originY;
    final float originZ;
    final float dimensionX;
    final float dimensionY;
    final float dimensionZ;
    final CubeDeformation grow;
    final boolean mirror;
    final float texScaleU;
    final float texScaleV;
    final Set<Direction> visibleFaces;

    public CubeDefinition(String comment, float texCoordU, float texCoordV, float originX, float originY,
            float originZ, float dimensionX, float dimensionY, float dimensionZ, CubeDeformation grow, boolean mirror,
            float texScaleU, float texScaleV, Set<Direction> visibleFaces) {
        this.comment = comment;
        this.texCoordU = texCoordU;
        this.texCoordV = texCoordV;
        this.originX = originX;
        this.originY = originY;
        this.originZ = originZ;
        this.dimensionX = dimensionX;
        this.dimensionY = dimensionY;
        this.dimensionZ = dimensionZ;
        this.grow = grow;
        this.mirror = mirror;
        this.texScaleU = texScaleU;
        this.texScaleV = texScaleV;
        this.visibleFaces = visibleFaces;
    }

    protected CubeDefinition() {
        this(null, 0, 0, 0, 0, 0, 0, 0, 0, CubeDeformation.NONE, false, 1, 1, CubeListBuilder.ALL_VISIBLE);
    }

    public ModelPart.Cube bake(int texWidth, int texHeight) {
        return new ModelPart.Cube((int) texCoordU, (int) texCoordV, originX, originY, originZ, dimensionX, dimensionY,
                dimensionZ, grow.growX, grow.growY, grow.growZ, mirror, texWidth * texScaleU, texHeight * texScaleV,
                visibleFaces);
    }
}
