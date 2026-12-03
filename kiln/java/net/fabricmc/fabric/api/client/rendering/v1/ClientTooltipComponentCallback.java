package net.fabricmc.fabric.api.client.rendering.v1;

/**
 * Kiln's stand-in for the Fabric API's {@code ClientTooltipComponentCallback}: a mod's own tooltip picture for its
 * {@code TooltipComponent} (ShulkerBoxTooltip's preview of a box's contents). {@code ClientTooltipComponent.create}
 * asks it first, as the Fabric API's mixin there does (D-304).
 */
public interface ClientTooltipComponentCallback {
    net.fabricmc.fabric.api.event.Event<ClientTooltipComponentCallback> EVENT =
            kiln.Constants.event(ClientTooltipComponentCallback.class);

    net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent getClientComponent(
            net.minecraft.world.inventory.tooltip.TooltipComponent data);
}
