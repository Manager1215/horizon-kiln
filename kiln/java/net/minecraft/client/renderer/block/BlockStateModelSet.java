package net.minecraft.client.renderer.block;

import java.util.Map;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Kiln's stand-in for {@code BlockStateModelSet}: each block state's model. The blocks' models are Horizon's, baked and
 * drawn in Rust, so the game's model manager gives an empty set (D-350): a mod that copies the map (Litematica's
 * schematic renderer, by an accessor on {@code modelByState}) copies nothing, and a model asked for is still a name.
 */
public class BlockStateModelSet implements net.fabricmc.fabric.api.client.renderer.v1.model.FabricBlockStateModelSet {
    /** The empty set the game's model manager gives in Kiln. */
    public static final BlockStateModelSet EMPTY = new BlockStateModelSet(Map.of(), null);

    private Map<BlockState, BlockStateModel> modelByState;
    private BlockStateModel missingModel;

    public BlockStateModelSet(Map<BlockState, BlockStateModel> modelByState, BlockStateModel missingModel) {
        this.modelByState = modelByState;
        this.missingModel = missingModel;
    }

    protected BlockStateModelSet() {
        this(Map.of(), null);
    }

    public BlockStateModel get(BlockState state) {
        BlockStateModel model = modelByState.get(state);
        if (model == null) {
            kiln.Missing.called("net.minecraft.client.renderer.block.BlockStateModelSet.get");
            return missingModel;
        }
        return model;
    }

    public BlockStateModel missingModel() {
        if (missingModel == null) {
            kiln.Missing.called("net.minecraft.client.renderer.block.BlockStateModelSet.missingModel");
        }
        return missingModel;
    }

    public net.minecraft.client.resources.model.sprite.Material.Baked getParticleMaterial(BlockState state) {
        kiln.Missing.called("net.minecraft.client.renderer.block.BlockStateModelSet.getParticleMaterial");
        return new net.minecraft.client.resources.model.sprite.Material.Baked(
                (net.minecraft.client.renderer.texture.TextureAtlasSprite) null, false);
    }
}
