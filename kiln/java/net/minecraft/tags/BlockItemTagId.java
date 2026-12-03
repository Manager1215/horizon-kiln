package net.minecraft.tags;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

/**
 * Kiln's stand-in for {@code BlockItemTagId}: the tag of blocks and the tag of items that share a name
 * ({@code BlockItemTags.BUTTONS}), which mods read for both (Puzzles Lib's tag maps, D-272).
 */
public record BlockItemTagId(TagKey<Block> block, TagKey<Item> item) {
    public static BlockItemTagId create(Identifier block, Identifier item) {
        return new BlockItemTagId(TagKey.create(Registries.BLOCK, block), TagKey.create(Registries.ITEM, item));
    }

    /** A vanilla tag's id, {@code minecraft:path}, for the block tag and the item tag. */
    public static BlockItemTagId create(String path) {
        Identifier id = Identifier.withDefaultNamespace(path);
        return create(id, id);
    }
}
