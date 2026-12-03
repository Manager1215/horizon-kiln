package net.fabricmc.fabric.api.block.v1;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockAndLightGetter;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Kiln's stand-in for Fabric's {@code FabricBlockState}, which the Fabric API adds to {@code BlockState}. A state's
 * appearance is the state itself, as Fabric's default gives it: Kiln's blocks are not {@code FabricBlock}s, so a
 * disguising block's own answer isn't asked (Presence Footsteps asks what the block under a foot looks like).
 */
public interface FabricBlockState {
    default BlockState getAppearance(BlockAndLightGetter renderView, BlockPos pos, Direction side,
            BlockState sourceState, BlockPos sourcePos) {
        return (BlockState) this;
    }
}
