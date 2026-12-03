package net.minecraft.client.model.geom.builders;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.Direction;

/**
 * Kiln's stand-in for the game's {@code CubeListBuilder} (D-309): the boxes of a model part, as a mod adds them. Plain
 * data, kept as the game keeps it, so a mod's layer definition is whole even though Kiln draws none of it.
 */
public class CubeListBuilder {
    static final Set<Direction> ALL_VISIBLE = EnumSet.allOf(Direction.class);

    private final List<CubeDefinition> cubes = new ArrayList<>();
    private int xTexOffs;
    private int yTexOffs;
    private boolean mirror;

    public CubeListBuilder() {}

    public static CubeListBuilder create() {
        return new CubeListBuilder();
    }

    public CubeListBuilder texOffs(int xTexOffs, int yTexOffs) {
        this.xTexOffs = xTexOffs;
        this.yTexOffs = yTexOffs;
        return this;
    }

    public CubeListBuilder mirror() {
        return mirror(true);
    }

    public CubeListBuilder mirror(boolean mirror) {
        this.mirror = mirror;
        return this;
    }

    private CubeListBuilder add(String comment, float u, float v, float x, float y, float z, float w, float h, float d,
            CubeDeformation grow, boolean mirror, float scaleU, float scaleV, Set<Direction> faces) {
        cubes.add(new CubeDefinition(comment, u, v, x, y, z, w, h, d, grow, mirror, scaleU, scaleV, faces));
        return this;
    }

    public CubeListBuilder addBox(String comment, float x, float y, float z, int w, int h, int d, CubeDeformation grow,
            int u, int v) {
        texOffs(u, v);
        return add(comment, xTexOffs, yTexOffs, x, y, z, w, h, d, grow, mirror, 1.0F, 1.0F, ALL_VISIBLE);
    }

    public CubeListBuilder addBox(String comment, float x, float y, float z, int w, int h, int d, int u, int v) {
        texOffs(u, v);
        return add(comment, xTexOffs, yTexOffs, x, y, z, w, h, d, CubeDeformation.NONE, mirror, 1.0F, 1.0F,
                ALL_VISIBLE);
    }

    public CubeListBuilder addBox(float x, float y, float z, float w, float h, float d) {
        return add(null, xTexOffs, yTexOffs, x, y, z, w, h, d, CubeDeformation.NONE, mirror, 1.0F, 1.0F, ALL_VISIBLE);
    }

    public CubeListBuilder addBox(float x, float y, float z, float w, float h, float d, Set<Direction> faces) {
        return add(null, xTexOffs, yTexOffs, x, y, z, w, h, d, CubeDeformation.NONE, mirror, 1.0F, 1.0F, faces);
    }

    public CubeListBuilder addBox(String comment, float x, float y, float z, float w, float h, float d) {
        return add(comment, xTexOffs, yTexOffs, x, y, z, w, h, d, CubeDeformation.NONE, mirror, 1.0F, 1.0F,
                ALL_VISIBLE);
    }

    public CubeListBuilder addBox(String comment, float x, float y, float z, float w, float h, float d,
            CubeDeformation grow) {
        return add(comment, xTexOffs, yTexOffs, x, y, z, w, h, d, grow, mirror, 1.0F, 1.0F, ALL_VISIBLE);
    }

    public CubeListBuilder addBox(float x, float y, float z, float w, float h, float d, boolean mirror) {
        return add(null, xTexOffs, yTexOffs, x, y, z, w, h, d, CubeDeformation.NONE, mirror, 1.0F, 1.0F, ALL_VISIBLE);
    }

    public CubeListBuilder addBox(float x, float y, float z, float w, float h, float d, CubeDeformation grow,
            float scaleU, float scaleV) {
        return add(null, xTexOffs, yTexOffs, x, y, z, w, h, d, grow, mirror, scaleU, scaleV, ALL_VISIBLE);
    }

    public CubeListBuilder addBox(float x, float y, float z, float w, float h, float d, CubeDeformation grow) {
        return add(null, xTexOffs, yTexOffs, x, y, z, w, h, d, grow, mirror, 1.0F, 1.0F, ALL_VISIBLE);
    }

    public List<CubeDefinition> getCubes() {
        return List.copyOf(cubes);
    }
}
