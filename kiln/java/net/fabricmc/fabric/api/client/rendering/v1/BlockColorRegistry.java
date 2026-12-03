package net.fabricmc.fabric.api.client.rendering.v1;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Kiln's stand-in for Fabric's {@code BlockColorRegistry} (D-281): the tints a mod gives its blocks (Tom's Simple
 * Storage's painted frames) are kept, so {@link #getFactory} answers what was registered; Horizon colours blocks from
 * their resources and draws none of them, which the log says once.
 */
public final class BlockColorRegistry {
    private static final Map<Block, BlockTintsFactory> FACTORIES = new ConcurrentHashMap<>();
    private static volatile boolean said;

    private BlockColorRegistry() {}

    public static void register(List<BlockTintSource> sources, Block... blocks) {
        register((BlockTintsFactory) null, blocks);
    }

    public static void register(BlockTintsFactory factory, Block... blocks) {
        for (Block block : blocks) {
            if (block != null && factory != null) {
                FACTORIES.put(block, factory);
            }
        }
        if (!said) {
            said = true;
            kiln.Native.log("a mod gave its blocks tint colours (BlockColorRegistry); Kiln doesn't draw them yet");
        }
    }

    public static BlockTintsFactory getFactory(BlockState state) {
        return state == null ? null : FACTORIES.get(state.getBlock());
    }
}
