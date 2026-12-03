package net.minecraft.client.renderer.blockentity;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.state.BrushableBlockRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.level.block.entity.BrushableBlockEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Kiln's stand-in for {@code BrushableBlockRenderer}, made for loading only (D-282, as D-224's): a mod registers it for
 * its own brushable blocks (Better Archeology's). Horizon draws the item in the sand; this draws nothing.
 */
public class BrushableBlockRenderer implements BlockEntityRenderer<BrushableBlockEntity, BrushableBlockRenderState> {
    public BrushableBlockRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public BrushableBlockRenderState createRenderState() {
        return new BrushableBlockRenderState();
    }

    @Override
    public void extractRenderState(BrushableBlockEntity entity, BrushableBlockRenderState state, float partialTick,
            Vec3 camera, ModelFeatureRenderer.CrumblingOverlay crumbling) {}

    @Override
    public void submit(BrushableBlockRenderState state, PoseStack pose, SubmitNodeCollector collector,
            CameraRenderState camera) {}
}
