package net.minecraft.references;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

/**
 * Kiln's stand-in for {@code BlockItemId}: the keys of a block and of its item, which a mod gives to the properties
 * of the block it makes ({@code setId}) and to its item (Farmer's Delight's {@code ModBlockItemIds}).
 */
public record BlockItemId(ResourceKey<Block> block, ResourceKey<Item> item) {
    public static BlockItemId create(Identifier block, Identifier item) {
        return new BlockItemId(ResourceKey.create(Registries.BLOCK, block), ResourceKey.create(Registries.ITEM, item));
    }

    public static BlockItemId create(String namespace, String path) {
        Identifier id = Identifier.fromNamespaceAndPath(namespace, path);
        return create(id, id);
    }

    /** A vanilla id, {@code minecraft:path}. */
    public static BlockItemId create(String path) {
        Identifier id = Identifier.withDefaultNamespace(path);
        return create(id, id);
    }
}
