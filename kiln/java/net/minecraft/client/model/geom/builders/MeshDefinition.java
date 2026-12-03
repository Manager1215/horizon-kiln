package net.minecraft.client.model.geom.builders;

import java.util.List;
import net.minecraft.client.model.geom.PartPose;

/** Kiln's stand-in for the game's {@code MeshDefinition} (D-309): a model's tree of parts, from its root. */
public class MeshDefinition {
    private final PartDefinition root;

    public MeshDefinition() {
        this(new PartDefinition(List.of(), PartPose.ZERO));
    }

    private MeshDefinition(PartDefinition root) {
        this.root = root;
    }

    public PartDefinition getRoot() {
        return root;
    }
}
