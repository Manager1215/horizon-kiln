package net.minecraft.client.renderer.blockentity.state;

/** Kiln's stand-in for {@code BrushableBlockRenderState}: what the game draws of suspicious sand (D-282); Horizon draws it. */
public class BrushableBlockRenderState extends BlockEntityRenderState {
    public final net.minecraft.client.renderer.item.ItemStackRenderState itemState =
            new net.minecraft.client.renderer.item.ItemStackRenderState();
    public int dustProgress;
    public net.minecraft.core.Direction hitDirection;

    public BrushableBlockRenderState() {}
}
