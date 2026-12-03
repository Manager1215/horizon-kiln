package net.fabricmc.fabric.api.client.rendering.v1;

import it.unimi.dsi.fastutil.ints.IntList;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Kiln's stand-in for Fabric's {@code BlockTintsFactory}: a block's tint colours at a place, which a mod gives
 * {@link BlockColorRegistry} (D-281). Horizon colours blocks from their resources, so Kiln never asks it.
 */
@FunctionalInterface
public interface BlockTintsFactory {
    void collect(BlockState state, BlockAndTintGetter level, BlockPos pos, IntList tints);
}
