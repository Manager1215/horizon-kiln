package net.minecraft.client.renderer.blockentity.state;

/**
 * Kiln's stand-in for {@code ShulkerBoxRenderState}: what the game draws of a shulker box, its facing, colour and how far
 * it is open (D-281). Horizon draws it; a mod's own state extends it (Lootr's loot shulker).
 */
public class ShulkerBoxRenderState extends BlockEntityRenderState {
    public net.minecraft.core.Direction direction = net.minecraft.core.Direction.NORTH;
    public net.minecraft.world.item.DyeColor color;
    public float progress;

    public ShulkerBoxRenderState() {}
}
