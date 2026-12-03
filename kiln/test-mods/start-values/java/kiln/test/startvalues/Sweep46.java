package kiln.test.startvalues;

import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.WeatheringCopperCollection;
import net.minecraft.world.level.gamerules.GameRuleCategory;
import net.minecraft.world.level.storage.loot.functions.LootItemConditionalFunction;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders;

/**
 * Fails to start unless the members of the game's classes that the sweep's "missing field" and "does not implement
 * the requested interface" mods named (D-275) are there and real: Fabric's registry aliases, the copper families, the
 * entity types, the game rule categories, the tool tiers' tags, an entity type's codec, the loot function's common
 * fields, the named int providers and the registries no mod had named.
 */
public final class Sweep46 implements ClientModInitializer {
    private abstract static class Fn extends LootItemConditionalFunction {
        static Object fields() {
            return RecordCodecBuilder.<Fn>create(i -> commonFields(i).apply(i, conditions -> null));
        }
    }

    @Override
    public void onInitializeClient() {
        // Fabric's registry aliases (the Assorted mods: FabricRegistryProvider.alias casts a registry to FabricRegistry).
        Registry<?> items = BuiltInRegistries.ITEM;
        check(items instanceof net.fabricmc.fabric.api.event.registry.FabricRegistry, "a registry isn't a FabricRegistry");
        ((net.fabricmc.fabric.api.event.registry.FabricRegistry) items).addAlias(
                Identifier.fromNamespaceAndPath("kiln_test", "old_stone"), Identifier.withDefaultNamespace("stone"));
        check(BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath("kiln_test", "old_stone")) == Items.STONE,
                "an alias doesn't find the item it names");
        check(BuiltInRegistries.ITEM.get(Identifier.fromNamespaceAndPath("kiln_test", "old_stone")).isPresent(),
                "an alias isn't in get()");

        // The copper families are collections of the four weather states, unwaxed and waxed (Easeon's copper mods).
        WeatheringCopperCollection<net.minecraft.world.level.block.Block> cut = Blocks.CUT_COPPER;
        check(cut.asList().size() == 8, "Blocks.CUT_COPPER hasn't eight blocks");
        check(cut.weathering().unaffected() == Blocks.CUT_COPPER.weathering().unaffected()
                && cut.waxed().oxidized() != cut.weathering().oxidized(), "CUT_COPPER's states are mixed up");
        check(Blocks.COPPER_DOOR.asList().size() == 8 && Items.COPPER_BARS.asList().size() == 8, "copper doors or bars");

        // Entity types the game names (Eat Mob, Breeze Spawn).
        check(EntityTypes.BAT != null && EntityTypes.BREEZE != null && EntityTypes.CREAKING != null
                && EntityTypes.OAK_BOAT != null && EntityTypes.CHEST_MINECART != null, "an entity type is null");
        check((Object) EntityTypes.BAT == (Object) EntityType.BAT, "EntityTypes.BAT isn't EntityType.BAT");
        check(EntityType.CODEC.parse(com.mojang.serialization.JsonOps.INSTANCE,
                new com.google.gson.JsonPrimitive("minecraft:pig")).result().orElse(null) == (Object) EntityType.PIG,
                "EntityType.CODEC doesn't read minecraft:pig");

        // Game rule categories (Pufferfish's Skills, Wither Spawn Animation).
        check(GameRuleCategory.CHAT.id().equals(Identifier.withDefaultNamespace("chat"))
                && GameRuleCategory.MOBS.id() != null && GameRuleCategory.PLAYER.id() != null
                && GameRuleCategory.SPAWNING.id() != null && GameRuleCategory.DROPS.id() != null, "a category has no id");
        check(GameRuleCategory.register(Identifier.fromNamespaceAndPath("kiln_test", "mine")).id().getNamespace()
                .equals("kiln_test"), "a mod's category lost its id");

        // The tool tiers' tags (the Assorted mods' HarvestTiers).
        check(BlockTags.INCORRECT_FOR_GOLD_TOOL.location().equals(Identifier.withDefaultNamespace("incorrect_for_gold_tool"))
                && BlockTags.INCORRECT_FOR_COPPER_TOOL != null, "a tool tier's tag is missing");

        // The loot function's common fields (Apoli) and the named int providers (Macaw's addons).
        check(Fn.fields() != null, "commonFields gave no codec part");
        ResourceKey<?> wool = ContextIntProviders.COOKING_TIME_WOOL_SLABS;
        check(wool != null && wool.identifier().getPath().equals("cooking/time_wool_slabs"), "a named int provider's key");
        check(ContextIntProviders.COMPOSTABLE_LOW != null && ContextIntProviders.BREWING_DEFAULT_USES != null,
                "a named int provider is null");

        // Registries no mod had named (Matcha Flavoured: an enchantment effect type).
        check(BuiltInRegistries.ENCHANTMENT_ENTITY_EFFECT_TYPE != null
                && BuiltInRegistries.ENCHANTMENT_ENTITY_EFFECT_TYPE.key().equals(
                        ResourceKey.createRegistryKey(Identifier.withDefaultNamespace("enchantment_entity_effect_type"))),
                "ENCHANTMENT_ENTITY_EFFECT_TYPE");
        // The generated tag and registry keys have their ids, each its own (Apoli puts them in a BiMap).
        check(net.minecraft.tags.EntityTypeTags.UNDEAD.location().equals(Identifier.withDefaultNamespace("undead"))
                && net.minecraft.tags.EntityTypeTags.UNDEAD != net.minecraft.tags.EntityTypeTags.ZOMBIES
                && net.minecraft.tags.EntityTypeTags.UNDEAD.registry().equals(Registries.ENTITY_TYPE),
                "EntityTypeTags.UNDEAD isn't minecraft:undead of the entity types");
        check(net.minecraft.tags.EntityTypeTags.SENSITIVE_TO_IMPALING != net.minecraft.tags.EntityTypeTags.SKELETONS,
                "two entity type tags are one");
        check(net.minecraft.world.entity.ai.village.poi.PoiTypes.ARMORER != null
                && net.minecraft.world.entity.ai.village.poi.PoiTypes.ARMORER.identifier().getPath().equals("armorer"),
                "PoiTypes.ARMORER has no key");
        System.err.println("Kiln Test Start Values: the sweep's fields are there");
    }

    private static void check(boolean ok, String what) {
        if (!ok) {
            throw new IllegalStateException("sweep 4/6: " + what);
        }
    }
}
