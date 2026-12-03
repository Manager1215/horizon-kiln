package net.minecraft.client.renderer.blockentity.state;

/**
 * Kiln's stand-in for {@code DecoratedPotRenderState}: what the game draws of a decorated pot (D-281). Horizon draws
 * it; a mod's own state extends it (Lootr's loot pot).
 */
public class DecoratedPotRenderState extends BlockEntityRenderState {
    public float yRot;
    public net.minecraft.world.level.block.entity.DecoratedPotBlockEntity.WobbleStyle wobbleStyle;
    public float wobbleProgress;
    public net.minecraft.world.level.block.entity.PotDecorations decorations =
            net.minecraft.world.level.block.entity.PotDecorations.EMPTY;
    public net.minecraft.core.Direction direction = net.minecraft.core.Direction.NORTH;

    public DecoratedPotRenderState() {}
}
