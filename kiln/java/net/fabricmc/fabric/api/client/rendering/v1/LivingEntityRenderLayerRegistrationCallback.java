package net.fabricmc.fabric.api.client.rendering.v1;

import net.fabricmc.fabric.api.event.Event;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.entity.EntityType;

/**
 * Kiln's stand-in for Fabric's {@code LivingEntityRenderLayerRegistrationCallback}: the layers a mod adds to a mob's
 * renderer (armour, a held item). Horizon draws mobs itself, so Kiln never fires it; it takes its listeners (D-235).
 */
@FunctionalInterface
public interface LivingEntityRenderLayerRegistrationCallback {
    Event<LivingEntityRenderLayerRegistrationCallback> EVENT =
            kiln.Constants.event(LivingEntityRenderLayerRegistrationCallback.class);

    void registerLayers(EntityType<?> entityType, LivingEntityRenderer<?, ?, ?> entityRenderer,
            RegistrationHelper registrationHelper, EntityRendererProvider.Context context);

    interface RegistrationHelper {
        void register(RenderLayer<?, ?> layer);
    }
}
