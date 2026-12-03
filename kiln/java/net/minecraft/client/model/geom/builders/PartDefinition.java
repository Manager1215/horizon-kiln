package net.minecraft.client.model.geom.builders;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;

/**
 * Kiln's stand-in for the game's {@code PartDefinition} (D-309): a model part's boxes, pose and named children, as a
 * mod builds them in its layer definition. Its children were not kept before, and {@code MeshDefinition.getRoot()}
 * was null (Wavey Capes stopped on it at start).
 */
public class PartDefinition {
    private final List<CubeDefinition> cubes;
    private final PartPose partPose;
    public Map<String, PartDefinition> children = new HashMap<>();

    public PartDefinition(List<CubeDefinition> cubes, PartPose partPose) {
        this.cubes = cubes;
        this.partPose = partPose;
    }

    protected PartDefinition() {
        this(List.of(), PartPose.ZERO);
    }

    public PartDefinition addOrReplaceChild(String name, CubeListBuilder cubes, PartPose pose) {
        return addOrReplaceChild(name, new PartDefinition(cubes.getCubes(), pose));
    }

    public PartDefinition addOrReplaceChild(String name, PartDefinition child) {
        PartDefinition previous = children.put(name, child);
        if (previous != null) {
            child.children.putAll(previous.children);
        }
        return child;
    }

    public PartDefinition clearRecursively() {
        PartDefinition cleared = new PartDefinition(List.of(), partPose);
        children.forEach((name, child) -> cleared.addOrReplaceChild(name, child.clearRecursively()));
        return cleared;
    }

    /** Keeps the named children whole; the others lose their boxes (theirs are looked at again, deeper). */
    public void retainPartsAndChildren(Set<String> names) {
        for (Map.Entry<String, PartDefinition> e : Map.copyOf(children).entrySet()) {
            PartDefinition child = e.getValue();
            if (!names.contains(e.getKey())) {
                PartDefinition emptied = new PartDefinition(List.of(), child.partPose);
                emptied.children.putAll(child.children);
                emptied.retainPartsAndChildren(names);
                children.put(e.getKey(), emptied);
            }
        }
    }

    /** Keeps the boxes of the named parts only, at any depth. */
    public void retainExactParts(Set<String> names) {
        for (Map.Entry<String, PartDefinition> e : Map.copyOf(children).entrySet()) {
            PartDefinition child = e.getValue();
            PartDefinition kept = names.contains(e.getKey()) ? new PartDefinition(child.cubes, child.partPose)
                    : new PartDefinition(List.of(), child.partPose);
            kept.children.putAll(child.children);
            kept.retainExactParts(names);
            children.put(e.getKey(), kept);
        }
    }

    public ModelPart bake(int texWidth, int texHeight) {
        Map<String, ModelPart> baked = new HashMap<>();
        children.forEach((name, child) -> baked.put(name, child.bake(texWidth, texHeight)));
        List<ModelPart.Cube> bakedCubes = cubes.stream().map(c -> c.bake(texWidth, texHeight)).toList();
        ModelPart part = new ModelPart(bakedCubes, baked);
        part.setInitialPose(partPose);
        part.loadPose(partPose);
        return part;
    }

    /**
     * The child by its name. Kiln's meshes of the game's own models are empty (as {@code HumanoidModel.createMesh}), so a
     * part the game's mesh would have is made empty here, and a mod adds its boxes to it as it would to the game's.
     */
    public PartDefinition getChild(String name) {
        return children.computeIfAbsent(name, n -> new PartDefinition(List.of(), PartPose.ZERO));
    }

    public PartPose getInitialPose() {
        return partPose;
    }
}
