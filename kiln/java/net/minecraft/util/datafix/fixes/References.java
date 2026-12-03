package net.minecraft.util.datafix.fixes;

import com.mojang.datafixers.DSL;

/**
 * Kiln's stand-in for {@code References}: the game's data fixer type references, each by its name (WorldEdit maps its
 * own legacy types onto them as it starts and reads {@code typeName()}). Kiln runs no data fixers of the game's.
 */
public class References {
    public static final DSL.TypeReference LEVEL = reference("level");
    public static final DSL.TypeReference PLAYER = reference("player");
    public static final DSL.TypeReference CHUNK = reference("chunk");
    public static final DSL.TypeReference OPTIONS = reference("options");
    public static final DSL.TypeReference STRUCTURE = reference("structure");
    public static final DSL.TypeReference BLOCK_ENTITY = reference("block_entity");
    public static final DSL.TypeReference ITEM_STACK = reference("item_stack");
    public static final DSL.TypeReference BLOCK_STATE = reference("block_state");
    public static final DSL.TypeReference ENTITY_TREE = reference("entity_tree");
    public static final DSL.TypeReference ENTITY = reference("entity");
    public static final DSL.TypeReference BLOCK_NAME = reference("block_name");
    public static final DSL.TypeReference ITEM_NAME = reference("item_name");
    public static final DSL.TypeReference BIOME = reference("biome");

    public References() {}

    private static DSL.TypeReference reference(String name) {
        return new DSL.TypeReference() {
            @Override
            public String typeName() {
                return name;
            }

            @Override
            public String toString() {
                return "@" + name;
            }
        };
    }
}
