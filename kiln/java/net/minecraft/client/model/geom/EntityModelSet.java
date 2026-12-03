package net.minecraft.client.model.geom;

import java.util.Map;
import net.minecraft.client.model.geom.builders.LayerDefinition;

/**
 * Kiln's stand-in for the game's {@code EntityModelSet} (D-309): the layer definitions by their location, baked on
 * request. Kiln has none of the game's own layers, so a layer it doesn't hold is still only a name (null, said once).
 */
public class EntityModelSet {
    /** The game's own empty set: what the game's model manager gives in Kiln (D-350). */
    public static final EntityModelSet EMPTY = new EntityModelSet(Map.of());

    public Map<ModelLayerLocation, LayerDefinition> roots;

    public EntityModelSet(Map<ModelLayerLocation, LayerDefinition> roots) {
        this.roots = roots;
    }

    protected EntityModelSet() {
        this(Map.of());
    }

    public ModelPart bakeLayer(ModelLayerLocation layer) {
        LayerDefinition definition = roots.get(layer);
        if (definition == null) {
            kiln.Missing.called("net.minecraft.client.model.geom.EntityModelSet.bakeLayer");
            return null;
        }
        return definition.bakeRoot();
    }
}
