package net.minecraft.world.level.block;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * Kiln's stand-in for {@code FireBlock}: the game's fire, {@code Blocks.FIRE}, as this class so a mod that casts it
 * to set what burns finds it (GlitchCore's {@code BlockHelper.registerFlammable}, D-314). It keeps the odds a mod
 * sets; Horizon burns the blocks.
 */
public class FireBlock extends BaseFireBlock {
    private final Map<Block, Integer> igniteOdds = new HashMap<>();
    private final Map<Block, Integer> burnOdds = new HashMap<>();

    public FireBlock(BlockBehaviour.Properties properties) {
        super(properties, 1.0F);
    }

    protected FireBlock() {
        super();
    }

    public int getBurnOdds(BlockState state) {
        return burnOdds.getOrDefault(state.getBlock(), 0);
    }

    public int getIgniteOdds(BlockState state) {
        return igniteOdds.getOrDefault(state.getBlock(), 0);
    }

    @Override
    protected boolean canBurn(BlockState state) {
        return getIgniteOdds(state) > 0;
    }

    public void setFlammable(Block block, int igniteOdds, int burnOdds) {
        this.igniteOdds.put(block, igniteOdds);
        this.burnOdds.put(block, burnOdds);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BlockStateProperties.AGE_15, PipeBlock.NORTH, PipeBlock.EAST, PipeBlock.SOUTH, PipeBlock.WEST,
                PipeBlock.UP);
    }
}
