// Kiln's stand-in for a Fabric API interface the Fabric API injects into a game class (D-346): its names and
// signatures, with simple bodies where Kiln can give the behaviour.

package net.fabricmc.fabric.api.block.v1;

import java.util.Objects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.BlockAndLightGetter;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

/** What the Fabric API adds to the game's Block. */
public interface FabricBlock {
    /** How the block looks to a neighbour (a facade's camouflage): itself by default. */
    default BlockState getAppearance(BlockState state, BlockAndLightGetter level, BlockPos pos, Direction side,
            BlockState sourceState, BlockPos sourcePos) {
        return state;
    }

    /** The enchanting power it gives a table near it: one for a block of the {@code enchantment_power_provider} tag. */
    default float getProvidedEnchantmentPower(BlockState state, BlockGetter level, BlockPos pos) {
        return kiln.Tags.in(net.minecraft.tags.BlockTags.ENCHANTMENT_POWER_PROVIDER, (Block) this) ? 1.0F : 0.0F;
    }

    /** What the Fabric API adds to the game's block properties: the id they were given. */
    interface FabricProperties {
        default ResourceKey<Block> blockId() {
            return ((BlockBehaviour.Properties) this).kiln$id();
        }

        default ResourceKey<Block> blockIdOrThrow() {
            return Objects.requireNonNull(blockId(), "Block id not set");
        }
    }
}
