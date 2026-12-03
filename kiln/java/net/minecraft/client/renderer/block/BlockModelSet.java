package net.minecraft.client.renderer.block;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.color.block.BlockColors;
import net.minecraft.client.renderer.block.model.BlockModel;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Kiln's stand-in for {@code BlockModelSet}: the blocks' models by state, falling back to their state models. Horizon
 * bakes and draws the blocks, so the game's model manager gives an empty set (D-350): its cache (read by Litematica's
 * accessor on {@code blockModelByStateCache}) holds nothing, and a model asked for is still a name.
 */
public class BlockModelSet {
    /** The empty set the game's model manager gives in Kiln. */
    public static final BlockModelSet EMPTY = new BlockModelSet(BlockStateModelSet.EMPTY, new HashMap<>(), null);

    private BlockStateModelSet fallback;
    private BlockColors blockColors;
    private Map<BlockState, BlockModel> blockModelByStateCache;

    public BlockModelSet(BlockStateModelSet fallback, Map<BlockState, BlockModel> cache, BlockColors blockColors) {
        this.fallback = fallback;
        this.blockModelByStateCache = cache;
        this.blockColors = blockColors;
    }

    protected BlockModelSet() {
        this(BlockStateModelSet.EMPTY, new HashMap<>(), null);
    }

    public BlockModel get(BlockState state) {
        BlockModel model = blockModelByStateCache.get(state);
        if (model == null) {
            kiln.Missing.called("net.minecraft.client.renderer.block.BlockModelSet.get");
        }
        return model;
    }
}
