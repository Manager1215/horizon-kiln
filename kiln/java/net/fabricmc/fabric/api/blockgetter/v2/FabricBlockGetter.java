// Kiln's stand-in for a Fabric API interface the Fabric API injects into a game class (D-346): its names and
// signatures, with simple bodies where Kiln can give the behaviour.

package net.fabricmc.fabric.api.blockgetter.v2;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.entity.BlockEntity;

/** What the Fabric API adds to the game's BlockGetter: a block entity's render data, and biomes where a getter has them. */
public interface FabricBlockGetter {
    /** The render data of the block entity at {@code pos}, or null when there is none. */
    default Object getBlockEntityRenderData(BlockPos pos) {
        BlockEntity entity = ((BlockGetter) this).getBlockEntity(pos);
        return entity == null ? null : entity.getRenderData();
    }

    /** Whether {@link #getBiomeFabric} gives biomes: not for a plain getter (a level overrides it). */
    default boolean hasBiomes() {
        return false;
    }

    default Holder<Biome> getBiomeFabric(BlockPos pos) {
        return null;
    }
}
