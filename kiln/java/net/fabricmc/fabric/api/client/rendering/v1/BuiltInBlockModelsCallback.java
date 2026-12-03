package net.fabricmc.fabric.api.client.rendering.v1;

import net.fabricmc.fabric.api.event.Event;
import net.minecraft.client.renderer.block.BuiltInBlockModels;

/**
 * Kiln's stand-in for Fabric's {@code BuiltInBlockModelsCallback}: the block models a mod builds in code (a chest's,
 * a skull's). Horizon draws blocks from their resources, so Kiln never fires it; it takes its listeners (D-235).
 */
@FunctionalInterface
public interface BuiltInBlockModelsCallback {
    Event<BuiltInBlockModelsCallback> EVENT = kiln.Constants.event(BuiltInBlockModelsCallback.class);

    void createBlockModels(BuiltInBlockModels.Builder builder);
}
