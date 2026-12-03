package net.minecraft.world.item.component;

import java.util.List;
import java.util.Optional;
import net.minecraft.core.HolderSet;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Kiln's stand-in for {@code Tool} (D-343): a tool's rules (which blocks it mines how fast, and whether they drop),
 * its default speed, the damage a block costs it, and whether it breaks blocks in creative. Mining is the game's;
 * the rules are what mods build on (Better Nether's shears copy the vanilla shears' rules).
 */
public record Tool(List<Tool.Rule> rules, float defaultMiningSpeed, int damagePerBlock,
        boolean canDestroyBlocksInCreative) {
    public static final com.mojang.serialization.Codec<Tool> CODEC =
            kiln.Constants.codec("net.minecraft.world.item.component.Tool.CODEC");

    public Tool {
        rules = rules == null ? List.of() : List.copyOf(rules);
    }

    /** The first rule with a speed for the block's, else the default. */
    public float getMiningSpeed(BlockState state) {
        for (Rule rule : rules) {
            if (rule.speed().isPresent() && rule.covers(state)) {
                return rule.speed().get();
            }
        }
        return defaultMiningSpeed;
    }

    /** The first rule that says whether the block drops, else no. */
    public boolean isCorrectForDrops(BlockState state) {
        for (Rule rule : rules) {
            if (rule.correctForDrops().isPresent() && rule.covers(state)) {
                return rule.correctForDrops().get();
            }
        }
        return false;
    }

    public static record Rule(HolderSet<Block> blocks, Optional<Float> speed, Optional<Boolean> correctForDrops) {
        public static Rule minesAndDrops(HolderSet<Block> blocks, float speed) {
            return new Rule(blocks, Optional.of(speed), Optional.of(true));
        }

        public static Rule deniesDrops(HolderSet<Block> blocks) {
            return new Rule(blocks, Optional.empty(), Optional.of(false));
        }

        public static Rule overrideSpeed(HolderSet<Block> blocks, float speed) {
            return new Rule(blocks, Optional.of(speed), Optional.empty());
        }

        boolean covers(BlockState state) {
            if (blocks == null || state == null || state.getBlock() == null) {
                return false;
            }
            try {
                return blocks.contains(state.getBlock().builtInRegistryHolder());
            } catch (RuntimeException e) {
                return false;
            }
        }
    }
}
