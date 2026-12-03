// Kiln's stand-in for a Fabric API interface the Fabric API injects into a game class (D-346): its names and
// signatures, with simple bodies where Kiln can give the behaviour.

package net.fabricmc.fabric.api.client.renderer.v1.model;

import java.util.function.Predicate;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.QuadEmitter;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;

/** What the Fabric API's renderer adds to {@link BlockStateModel}. Horizon draws the world (D-205): a model's quads go nowhere. */
public interface FabricBlockStateModel {
    default void emitQuads(QuadEmitter emitter, BlockAndTintGetter level, BlockPos pos, BlockState state,
            RandomSource random, Predicate<Direction> cullTest) {
        kiln.Missing.called("net.fabricmc.fabric.api.client.renderer.v1.model.FabricBlockStateModel.emitQuads");
    }

    default Object createGeometryKey(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random) {
        return null;
    }

    /** The particle sprite at a position: the model's own. */
    default Material.Baked particleMaterial(BlockAndTintGetter level, BlockPos pos, BlockState state) {
        return ((BlockStateModel) this).particleMaterial();
    }

    default int materialFlags(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random) {
        return 0;
    }

    default boolean hasMaterialFlag(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random,
            int flag) {
        return (materialFlags(level, pos, state, random) & flag) != 0;
    }
}
