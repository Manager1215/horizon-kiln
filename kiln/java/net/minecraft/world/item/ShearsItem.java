package net.minecraft.world.item;

import java.util.List;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.component.Tool;
import net.minecraft.world.level.block.Block;

/** Kiln's stand-in for {@code ShearsItem} (D-343): shears, and the vanilla shears' tool rules mods build on. */
public class ShearsItem extends Item {
    public ShearsItem(Item.Properties properties) {
        super(properties);
    }

    protected ShearsItem() {
        super(kiln.Constants.itemProperties());
    }

    /**
     * As the game's, by tags: leaves at 15, wool at 5; one block a damage, and they break blocks in creative. The
     * game's cobweb, vine and glow lichen rules (blocks by their holders) are the game's own shears'.
     */
    public static Tool createToolProperties() {
        HolderGetter<Block> blocks = BuiltInRegistries.acquireBootstrapRegistrationLookup(BuiltInRegistries.BLOCK);
        return new Tool(List.of(Tool.Rule.overrideSpeed(blocks.getOrThrow(BlockTags.LEAVES), 15.0F),
                Tool.Rule.overrideSpeed(blocks.getOrThrow(BlockTags.WOOL), 5.0F)), 1.0F, 1, true);
    }
}
