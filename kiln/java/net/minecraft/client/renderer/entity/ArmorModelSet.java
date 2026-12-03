package net.minecraft.client.renderer.entity;

import com.google.common.collect.ImmutableMap;
import java.util.function.Function;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.world.entity.EquipmentSlot;

/**
 * Kiln's stand-in for {@code ArmorModelSet}: one thing for each armour slot (a model layer, a layer's definition, a
 * baked model), as the game's record (D-345). Horizon draws the armour; mods build their armour layers with it.
 */
public record ArmorModelSet<T>(T head, T chest, T legs, T feet) {
    public T get(EquipmentSlot slot) {
        return switch (slot) {
            case HEAD -> head;
            case CHEST -> chest;
            case LEGS -> legs;
            case FEET -> feet;
            default -> throw new IllegalStateException("No model for slot: " + slot);
        };
    }

    public <U> ArmorModelSet<U> map(Function<? super T, ? extends U> mapper) {
        return new ArmorModelSet<>(mapper.apply(head), mapper.apply(chest), mapper.apply(legs), mapper.apply(feet));
    }

    public void putFrom(ArmorModelSet<LayerDefinition> definitions, ImmutableMap.Builder<T, LayerDefinition> into) {
        into.put(head, definitions.head);
        into.put(chest, definitions.chest);
        into.put(legs, definitions.legs);
        into.put(feet, definitions.feet);
    }

    public static <M extends HumanoidModel<?>> ArmorModelSet<M> bake(ArmorModelSet<ModelLayerLocation> layers,
            EntityModelSet models, Function<ModelPart, M> factory) {
        return layers.map(layer -> factory.apply(models.bakeLayer(layer)));
    }
}
