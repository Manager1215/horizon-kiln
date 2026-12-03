package net.minecraft.client.model.geom;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;
import net.minecraft.core.Direction;

/**
 * Kiln's stand-in for the game's {@code ModelPart} (D-309): a baked model part's tree, pose and boxes, as data. Its
 * children, poses and look-ups are the game's, so a mod that bakes its layer at start and walks or poses its parts
 * goes on; a child the game's model would have and Kiln's lacks is made empty (getChild). Drawing stays Horizon's: {@code render}, {@code compile}, {@code visit} and the PoseStack calls draw nothing
 * and say so once (kiln.Missing), and a cube has no polygons.
 */
public class ModelPart {
    public float x;
    public float y;
    public float z;
    public float xRot;
    public float yRot;
    public float zRot;
    public float xScale = 1.0F;
    public float yScale = 1.0F;
    public float zScale = 1.0F;
    public boolean visible = true;
    public boolean skipDraw;
    public List<Cube> cubes;
    public Map<String, ModelPart> children;
    public PartPose initialPose = PartPose.ZERO;

    public ModelPart(List<Cube> cubes, Map<String, ModelPart> children) {
        this.cubes = cubes;
        this.children = children;
    }

    protected ModelPart() {
        this(List.of(), new HashMap<>());
    }

    public PartPose storePose() {
        return new PartPose(x, y, z, xRot, yRot, zRot, xScale, yScale, zScale);
    }

    public PartPose getInitialPose() {
        return initialPose;
    }

    public void setInitialPose(PartPose pose) {
        this.initialPose = pose;
    }

    public void resetPose() {
        loadPose(initialPose);
    }

    public void loadPose(PartPose pose) {
        x = pose.x();
        y = pose.y();
        z = pose.z();
        xRot = pose.xRot();
        yRot = pose.yRot();
        zRot = pose.zRot();
        xScale = pose.xScale();
        yScale = pose.yScale();
        zScale = pose.zScale();
    }

    public void copyFrom(ModelPart other) {
        loadPose(other.storePose());
    }

    public boolean hasChild(String name) {
        return children.containsKey(name);
    }

    /**
     * The child by its name. The game's throws for a name it lacks; Kiln's game models are empty (it holds none of the
     * game's own meshes, as {@code HumanoidModel.createMesh}), so a part they would have is made empty here instead.
     */
    public ModelPart getChild(String name) {
        ModelPart child = children.get(name);
        if (child == null) {
            child = new ModelPart(List.of(), new HashMap<>());
            try {
                children.put(name, child);
            } catch (UnsupportedOperationException fixed) {
                // A mod's own unmodifiable map of children: the part is only given, not kept.
            }
        }
        return child;
    }

    public boolean isEmpty() {
        return cubes.isEmpty();
    }

    public void setPos(float x, float y, float z) {
        this.x = x;
        this.y = y;
        this.z = z;
    }

    public void setRotation(float xRot, float yRot, float zRot) {
        this.xRot = xRot;
        this.yRot = yRot;
        this.zRot = zRot;
    }

    public void render(com.mojang.blaze3d.vertex.PoseStack poseStack, com.mojang.blaze3d.vertex.VertexConsumer buffer,
            int light, int overlay) {
        kiln.Missing.called("net.minecraft.client.model.geom.ModelPart.render");
    }

    public void render(com.mojang.blaze3d.vertex.PoseStack poseStack, com.mojang.blaze3d.vertex.VertexConsumer buffer,
            int light, int overlay, int color) {
        kiln.Missing.called("net.minecraft.client.model.geom.ModelPart.render");
    }

    public void getExtentsForGui(com.mojang.blaze3d.vertex.PoseStack poseStack, Consumer<org.joml.Vector3fc> output) {
        kiln.Missing.called("net.minecraft.client.model.geom.ModelPart.getExtentsForGui");
    }

    public void visit(com.mojang.blaze3d.vertex.PoseStack poseStack, Visitor visitor) {
        kiln.Missing.called("net.minecraft.client.model.geom.ModelPart.visit");
    }

    public void translateAndRotate(com.mojang.blaze3d.vertex.PoseStack poseStack) {
        kiln.Missing.called("net.minecraft.client.model.geom.ModelPart.translateAndRotate");
    }

    public void compile(com.mojang.blaze3d.vertex.PoseStack.Pose pose, com.mojang.blaze3d.vertex.VertexConsumer buffer,
            int light, int overlay, int color) {
        kiln.Missing.called("net.minecraft.client.model.geom.ModelPart.compile");
    }

    /** This part and every part under it, this one first, as the game's. */
    public List<ModelPart> getAllParts() {
        List<ModelPart> all = new ArrayList<>();
        all.add(this);
        addAllChildren((name, part) -> all.add(part));
        return all;
    }

    /** This part as "root" and every part under it by its name, as the game's. */
    public Function<String, ModelPart> createPartLookup() {
        Map<String, ModelPart> byName = new HashMap<>();
        byName.put("root", this);
        addAllChildren(byName::putIfAbsent);
        return byName::get;
    }

    public void addAllChildren(BiConsumer<String, ModelPart> consumer) {
        for (Map.Entry<String, ModelPart> e : children.entrySet()) {
            consumer.accept(e.getKey(), e.getValue());
            e.getValue().addAllChildren(consumer);
        }
    }

    public static interface Visitor {
        void visit(com.mojang.blaze3d.vertex.PoseStack.Pose pose, String path, int index, Cube cube);
    }

    public static class Cube {
        public Polygon[] polygons;
        public float minX;
        public float minY;
        public float minZ;
        public float maxX;
        public float maxY;
        public float maxZ;

        public Cube(int texCoordU, int texCoordV, float originX, float originY, float originZ, float dimensionX,
                float dimensionY, float dimensionZ, float growX, float growY, float growZ, boolean mirror,
                float texWidth, float texHeight, Set<Direction> visibleFaces) {
            this.minX = originX;
            this.minY = originY;
            this.minZ = originZ;
            this.maxX = originX + dimensionX;
            this.maxY = originY + dimensionY;
            this.maxZ = originZ + dimensionZ;
            // No polygons: Kiln draws no mod model (Horizon draws in Rust), and nothing reads them but the drawing.
            this.polygons = new Polygon[0];
        }

        protected Cube() {
            this.polygons = new Polygon[0];
        }

        public void compile(com.mojang.blaze3d.vertex.PoseStack.Pose pose,
                com.mojang.blaze3d.vertex.VertexConsumer buffer, int light, int overlay, int color) {
            kiln.Missing.called("net.minecraft.client.model.geom.ModelPart.Cube.compile");
        }
    }

    public static record Polygon(Vertex[] vertices, org.joml.Vector3fc normal) {
        public Polygon(Vertex[] vertices, float u0, float v0, float u1, float v1, float texWidth, float texHeight,
                boolean mirror, Direction direction) {
            this(vertices, (org.joml.Vector3fc) null);
        }
    }

    public static record Vertex(float x, float y, float z, float u, float v) {
        /** The game's: a model's units are sixteenths of a block (Better Block Entities reads them, D-316). */
        public float worldX() {
            return x / 16.0F;
        }

        public float worldY() {
            return y / 16.0F;
        }

        public float worldZ() {
            return z / 16.0F;
        }
    }
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    public net.minecraft.client.model.geom.ModelPart.Cube getRandomCube(net.minecraft.util.RandomSource p0) { kiln.Missing.called("net.minecraft.client.model.geom.ModelPart.getRandomCube"); return null; }
    // End of what tools/kiln-stubs.py generated.
}
