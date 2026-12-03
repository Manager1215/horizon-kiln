package net.minecraft.core.registries;

import net.minecraft.core.DefaultedMappedRegistry;
import net.minecraft.core.DefaultedRegistry;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntityType;

/**
 * Kiln's stand-in for {@code BuiltInRegistries}: what the Java mods register. A mod's item meets Horizon's import of
 * the mod's data by its id: Kiln runs the item's code when a player uses Horizon's item of that id.
 */
public final class BuiltInRegistries {
    public static final DefaultedRegistry<Block> BLOCK = new DefaultedMappedRegistry<>("minecraft:air", Registries.BLOCK);
    public static final DefaultedRegistry<Item> ITEM = new DefaultedMappedRegistry<>("minecraft:air", Registries.ITEM);
    public static final Registry<SoundEvent> SOUND_EVENT = new kiln.GameSoundRegistry();
    public static final Registry<BlockEntityType<?>> BLOCK_ENTITY_TYPE = new MappedRegistry<>(Registries.BLOCK_ENTITY_TYPE);
    public static final DefaultedRegistry<net.minecraft.world.level.material.Fluid> FLUID = defaulted("fluid");
    public static final Registry<DataComponentType<?>> DATA_COMPONENT_TYPE =
            new MappedRegistry<>(Registries.DATA_COMPONENT_TYPE);
    public static final Registry<net.minecraft.world.item.crafting.RecipeType<?>> RECIPE_TYPE =
            new MappedRegistry<>(Registries.RECIPE_TYPE);
    public static final DefaultedRegistry<net.minecraft.world.entity.EntityType<?>> ENTITY_TYPE = defaulted("entity_type");
    public static final Registry<net.minecraft.core.particles.ParticleType<?>> PARTICLE_TYPE = registry("particle_type");
    public static final Registry<net.minecraft.world.effect.MobEffect> MOB_EFFECT = registry("mob_effect");
    public static final Registry<net.minecraft.world.item.alchemy.Potion> POTION = registry("potion");
    /** Kiln's own: the game's enchantments (data, not built in), filled from its resources (kiln.GameEnchantments). */
    public static final Registry<net.minecraft.world.item.enchantment.Enchantment> kiln$ENCHANTMENT = registry("enchantment");
    /** The level's {@code Registries.WORLD_CLOCK}: the game's two clocks ({@code WorldClock.kiln$holder}, D-210). */
    public static final Registry<net.minecraft.world.clock.WorldClock> kiln$WORLD_CLOCK = registry("world_clock");
    /** The level's {@code Registries.STRUCTURE}: the game's structures as the game names them (D-210). */
    public static final Registry<net.minecraft.world.level.levelgen.structure.Structure> kiln$STRUCTURE =
            registry("worldgen/structure");

    static {
        // Vanilla's Bootstrap fills the registries before any mod runs: the game's blocks and items Kiln names are in
        // them too.
        // Started from Items itself, this returns at once (its class is being made on this thread). The fluids come
        // before the items: the game's buckets hold them.
        try {
            Class.forName(Blocks.class.getName());
            Class.forName(net.minecraft.world.level.material.Fluids.class.getName());
            Class.forName(Items.class.getName());
            Class.forName(net.minecraft.world.entity.EntityType.class.getName());
            Class.forName(net.minecraft.core.particles.ParticleTypes.class.getName());
            Class.forName(net.minecraft.world.effect.MobEffects.class.getName());
            Class.forName(net.minecraft.world.item.alchemy.Potions.class.getName());
        } catch (ClassNotFoundException e) {
            throw new IllegalStateException(e);
        }
    }

    private BuiltInRegistries() {}

    /** Kiln's own: the registries a generated stand-in names (below), empty until the mods register in them. */
    private static <T> Registry<T> registry(String name) {
        return new MappedRegistry<>(ResourceKey.createRegistryKey(Identifier.withDefaultNamespace(registryId(name))));
    }

    /**
     * A registry's id: the one {@link Registries} gives the constant of this name ({@code feature_type} is
     * {@code worldgen/feature_type}, which Balm finds a registry by, D-272), else the name.
     */
    private static String registryId(String name) {
        try {
            Object key = Registries.class.getField(name.toUpperCase(java.util.Locale.ROOT)).get(null);
            if (key instanceof ResourceKey<?> resourceKey) {
                return resourceKey.identifier().getPath();
            }
        } catch (ReflectiveOperationException e) {
            // No such constant: the registry has the name it was given.
        }
        return name;
    }

    private static <T> DefaultedRegistry<T> defaulted(String name) {
        String fallback = switch (name) {
            case "fluid" -> "minecraft:empty";
            case "entity_type" -> "minecraft:pig";
            default -> "minecraft:air";
        };
        return new DefaultedMappedRegistry<>(fallback, ResourceKey.createRegistryKey(Identifier.withDefaultNamespace(name)));
    }
    /** The recipe book's categories: a mod registers its own (a recipe book tab for its station, D-165). */
    public static final Registry<net.minecraft.world.item.crafting.RecipeBookCategory> RECIPE_BOOK_CATEGORY =
            registry("recipe_book_category");
    /** The registry itself is the lookup a mod's bootstrap reads tags and entries through (Farmer's Delight's knives). */
    public static <T> net.minecraft.core.HolderGetter<T> acquireBootstrapRegistrationLookup(net.minecraft.core.Registry<T> registry) { return registry; }
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    public static final net.minecraft.core.Registry<net.minecraft.world.inventory.MenuType<?>> MENU = registry("menu");
    public static final net.minecraft.core.Registry<net.minecraft.world.item.crafting.RecipeSerializer<?>> RECIPE_SERIALIZER = registry("recipe_serializer");
    public static final net.minecraft.core.Registry<net.minecraft.world.level.levelgen.feature.treedecorators.TreeDecoratorType<?>> TREE_DECORATOR_TYPE = registry("tree_decorator_type");
    public static final net.minecraft.core.Registry<net.minecraft.world.item.CreativeModeTab> CREATIVE_MODE_TAB = registry("creative_mode_tab");
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    public static final net.minecraft.core.component.DataComponentInitializers DATA_COMPONENT_INITIALIZERS = new net.minecraft.core.component.DataComponentInitializers();
    public static final net.minecraft.core.DefaultedRegistry<net.minecraft.world.level.gameevent.GameEvent> GAME_EVENT = defaulted("game_event");
    public static final net.minecraft.core.Registry<net.minecraft.util.debug.DebugSubscription<?>> DEBUG_SUBSCRIPTION = registry("debug_subscription");
    public static final net.minecraft.core.Registry<net.minecraft.resources.Identifier> CUSTOM_STAT = registry("custom_stat");
    public static final net.minecraft.core.DefaultedRegistry<net.minecraft.world.level.chunk.status.ChunkStatus> CHUNK_STATUS = defaulted("chunk_status");
    public static final net.minecraft.core.Registry<net.minecraft.world.level.levelgen.structure.templatesystem.RuleTestType<?>> RULE_TEST = registry("rule_test");
    public static final net.minecraft.core.Registry<net.minecraft.world.level.levelgen.structure.templatesystem.rule.blockentity.RuleBlockEntityModifierType<?>> RULE_BLOCK_ENTITY_MODIFIER = registry("rule_block_entity_modifier");
    public static final net.minecraft.core.Registry<net.minecraft.world.level.levelgen.structure.templatesystem.PosRuleTestType<?>> POS_RULE_TEST = registry("pos_rule_test");
    public static final net.minecraft.core.Registry<net.minecraft.world.entity.ai.attributes.Attribute> ATTRIBUTE = registry("attribute");
    public static final net.minecraft.core.Registry<net.minecraft.world.level.gameevent.PositionSourceType<?>> POSITION_SOURCE_TYPE = registry("position_source_type");
    public static final net.minecraft.core.Registry<net.minecraft.commands.synchronization.ArgumentTypeInfo<?, ?>> COMMAND_ARGUMENT_TYPE = registry("command_argument_type");
    public static final net.minecraft.core.Registry<net.minecraft.stats.StatType<?>> STAT_TYPE = registry("stat_type");
    public static final net.minecraft.core.DefaultedRegistry<net.minecraft.world.entity.npc.villager.VillagerType> VILLAGER_TYPE = defaulted("villager_type");
    public static final net.minecraft.core.DefaultedRegistry<net.minecraft.world.entity.npc.villager.VillagerProfession> VILLAGER_PROFESSION = defaulted("villager_profession");
    public static final net.minecraft.core.Registry<net.minecraft.world.entity.ai.village.poi.PoiType> POINT_OF_INTEREST_TYPE = registry("point_of_interest_type");
    public static final net.minecraft.core.DefaultedRegistry<net.minecraft.world.entity.ai.memory.MemoryModuleType<?>> MEMORY_MODULE_TYPE = defaulted("memory_module_type");
    public static final net.minecraft.core.DefaultedRegistry<net.minecraft.world.entity.ai.sensing.SensorType<?>> SENSOR_TYPE = defaulted("sensor_type");
    public static final net.minecraft.core.Registry<net.minecraft.world.entity.schedule.Activity> ACTIVITY = registry("activity");
    public static final net.minecraft.core.Registry<com.mojang.serialization.MapCodec<? extends net.minecraft.world.level.storage.loot.entries.LootPoolEntryContainer>> LOOT_POOL_ENTRY_TYPE = registry("loot_pool_entry_type");
    public static final net.minecraft.core.Registry<com.mojang.serialization.MapCodec<? extends net.minecraft.world.level.storage.loot.functions.LootItemFunction>> LOOT_FUNCTION_TYPE = registry("loot_function_type");
    public static final net.minecraft.core.Registry<com.mojang.serialization.MapCodec<? extends net.minecraft.world.level.storage.loot.predicates.LootItemCondition>> LOOT_CONDITION_TYPE = registry("loot_condition_type");
    public static final net.minecraft.core.Registry<com.mojang.serialization.MapCodec<? extends net.minecraft.world.level.storage.loot.providers.number.floats.ContextFloatProvider>> CONTEXT_FLOAT_PROVIDER_TYPE = registry("context_float_provider_type");
    public static final net.minecraft.core.Registry<com.mojang.serialization.MapCodec<? extends net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProvider>> CONTEXT_INT_PROVIDER_TYPE = registry("context_int_provider_type");
    public static final net.minecraft.core.Registry<com.mojang.serialization.MapCodec<? extends net.minecraft.world.level.storage.loot.providers.nbt.NbtProvider>> LOOT_NBT_PROVIDER_TYPE = registry("loot_nbt_provider_type");
    public static final net.minecraft.core.Registry<net.minecraft.world.level.levelgen.heightproviders.HeightProviderType<?>> HEIGHT_PROVIDER_TYPE = registry("height_provider_type");
    public static final net.minecraft.core.Registry<net.minecraft.world.level.levelgen.blockpredicates.BlockPredicateType<?>> BLOCK_PREDICATE_TYPE = registry("block_predicate_type");
    public static final net.minecraft.core.Registry<com.mojang.serialization.MapCodec<? extends net.minecraft.world.level.levelgen.carver.WorldCarver>> CARVER_TYPE = registry("carver_type");
    public static final net.minecraft.core.Registry<com.mojang.serialization.MapCodec<? extends net.minecraft.world.level.levelgen.feature.Feature>> FEATURE_TYPE = registry("feature_type");
    public static final net.minecraft.core.Registry<com.mojang.serialization.MapCodec<? extends net.minecraft.world.level.levelgen.structure.placement.StructurePlacement>> STRUCTURE_PLACEMENT = registry("structure_placement");
    public static final net.minecraft.core.Registry<net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType> STRUCTURE_PIECE = registry("structure_piece");
    public static final net.minecraft.core.Registry<net.minecraft.world.level.levelgen.structure.StructureType<?>> STRUCTURE_TYPE = registry("structure_type");
    public static final net.minecraft.core.Registry<com.mojang.serialization.MapCodec<? extends net.minecraft.world.level.levelgen.placement.PlacementModifier>> PLACEMENT_MODIFIER_TYPE = registry("placement_modifier_type");
    public static final net.minecraft.core.Registry<com.mojang.serialization.MapCodec<? extends net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider>> BLOCK_STATE_PROVIDER_TYPE = registry("block_state_provider_type");
    public static final net.minecraft.core.Registry<net.minecraft.world.level.levelgen.feature.foliageplacers.FoliagePlacerType<?>> FOLIAGE_PLACER_TYPE = registry("foliage_placer_type");
    public static final net.minecraft.core.Registry<net.minecraft.world.level.levelgen.feature.trunkplacers.TrunkPlacerType<?>> TRUNK_PLACER_TYPE = registry("trunk_placer_type");
    public static final net.minecraft.core.Registry<net.minecraft.world.level.levelgen.feature.rootplacers.RootPlacerType<?>> ROOT_PLACER_TYPE = registry("root_placer_type");
    public static final net.minecraft.core.Registry<net.minecraft.world.level.levelgen.feature.featuresize.FeatureSizeType<?>> FEATURE_SIZE_TYPE = registry("feature_size_type");
    public static final net.minecraft.core.Registry<com.mojang.serialization.MapCodec<? extends net.minecraft.world.level.biome.BiomeSource>> BIOME_SOURCE = registry("biome_source");
    public static final net.minecraft.core.Registry<com.mojang.serialization.MapCodec<? extends net.minecraft.world.level.chunk.ChunkGenerator>> CHUNK_GENERATOR = registry("chunk_generator");
    public static final net.minecraft.core.Registry<com.mojang.serialization.MapCodec<? extends net.minecraft.world.level.levelgen.material.condition.MaterialCondition>> MATERIAL_CONDITION_TYPE = registry("material_condition_type");
    public static final net.minecraft.core.Registry<com.mojang.serialization.MapCodec<? extends net.minecraft.world.level.levelgen.material.rule.MaterialRule>> MATERIAL_RULE_TYPE = registry("material_rule_type");
    public static final net.minecraft.core.Registry<com.mojang.serialization.MapCodec<? extends net.minecraft.world.level.levelgen.densityfunction.DensityFunction>> DENSITY_FUNCTION_TYPE = registry("density_function_type");
    public static final net.minecraft.core.Registry<com.mojang.serialization.MapCodec<? extends net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessor>> STRUCTURE_PROCESSOR = registry("structure_processor");
    public static final net.minecraft.core.Registry<net.minecraft.world.level.levelgen.structure.pools.StructurePoolElementType<?>> STRUCTURE_POOL_ELEMENT = registry("structure_pool_element");
    public static final net.minecraft.core.Registry<com.mojang.serialization.MapCodec<? extends net.minecraft.world.level.levelgen.structure.pools.alias.PoolAliasBinding>> POOL_ALIAS_BINDING_TYPE = registry("pool_alias_binding_type");
    public static final net.minecraft.core.Registry<net.minecraft.advancements.triggers.CriterionTrigger<?>> TRIGGER_TYPES = registry("trigger_types");
    public static final net.minecraft.core.Registry<net.minecraft.network.chat.numbers.NumberFormatType<?>> NUMBER_FORMAT_TYPE = registry("number_format_type");
    public static final net.minecraft.core.Registry<net.minecraft.world.level.gamerules.GameRule<?>> GAME_RULE = registry("game_rule");
    public static final net.minecraft.core.Registry<com.mojang.serialization.Codec<? extends net.minecraft.advancements.predicates.entity.EntitySubPredicate>> ENTITY_SUB_PREDICATE_TYPE = registry("entity_sub_predicate_type");
    public static final net.minecraft.core.Registry<net.minecraft.core.component.predicates.DataComponentPredicate.Type<?>> DATA_COMPONENT_PREDICATE_TYPE = registry("data_component_predicate_type");
    public static final net.minecraft.core.Registry<net.minecraft.world.level.saveddata.maps.MapDecorationType> MAP_DECORATION_TYPE = registry("map_decoration_type");
    public static final net.minecraft.core.Registry<net.minecraft.core.component.DataComponentType<?>> ENCHANTMENT_EFFECT_COMPONENT_TYPE = registry("enchantment_effect_component_type");
    public static final net.minecraft.core.Registry<com.mojang.serialization.MapCodec<? extends net.minecraft.world.item.enchantment.LevelBasedValue>> ENCHANTMENT_LEVEL_BASED_VALUE_TYPE = registry("enchantment_level_based_value_type");
    public static final net.minecraft.core.Registry<net.minecraft.world.item.consume_effects.ConsumeEffect.Type<?>> CONSUME_EFFECT_TYPE = registry("consume_effect_type");
    public static final net.minecraft.core.Registry<net.minecraft.world.item.crafting.display.RecipeDisplay.Type<?>> RECIPE_DISPLAY = registry("recipe_display");
    public static final net.minecraft.core.Registry<net.minecraft.world.item.crafting.display.SlotDisplay.Type<?>> SLOT_DISPLAY = registry("slot_display");
    public static final net.minecraft.core.Registry<net.minecraft.server.level.TicketType> TICKET_TYPE = registry("ticket_type");
    public static final net.minecraft.core.Registry<net.minecraft.server.jsonrpc.IncomingRpcMethod<?, ?>> INCOMING_RPC_METHOD = registry("incoming_rpc_method");
    public static final net.minecraft.core.Registry<net.minecraft.server.jsonrpc.OutgoingRpcMethod<?, ?>> OUTGOING_RPC_METHOD = registry("outgoing_rpc_method");
    public static final net.minecraft.core.Registry<net.minecraft.world.attribute.EnvironmentAttribute<?>> ENVIRONMENT_ATTRIBUTE = registry("environment_attribute");
    public static final net.minecraft.core.Registry<net.minecraft.world.attribute.AttributeType<?>> ATTRIBUTE_TYPE = registry("attribute_type");
    public static final net.minecraft.core.Registry<com.mojang.serialization.MapCodec<? extends net.minecraft.world.item.slot.SlotSource>> SLOT_SOURCE_TYPE = registry("slot_source_type");
    public static final net.minecraft.core.Registry<net.minecraft.util.context.ContextKeySet> CONTEXT_KEY_SET = registry("context_key_set");
    public static void bootStrap() { kiln.Missing.called("net.minecraft.core.registries.BuiltInRegistries.bootStrap"); }
    public static void createContents() { kiln.Missing.called("net.minecraft.core.registries.BuiltInRegistries.createContents"); }
    public static interface RegistryBootstrap<T> {
        java.lang.Object run(net.minecraft.core.Registry<T> p0);
    }
    // End of what tools/kiln-stubs.py generated.

    /**
     * The registry of the registries, as the game's {@code minecraft:root}: each registry here by its key (D-235:
     * Puzzles Lib finds a registry by its key in it, {@code REGISTRY.getOptional(key)}). Made last, so every registry
     * above is there; the level's data registries Kiln keeps here ({@code kiln$}) are not built in, so not in it.
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static final Registry<? extends Registry<?>> REGISTRY = kiln$root();

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static Registry<? extends Registry<?>> kiln$root() {
        Registry root = new MappedRegistry<>(ResourceKey.createRegistryKey(Identifier.withDefaultNamespace("root")));
        for (java.lang.reflect.Field field : BuiltInRegistries.class.getDeclaredFields()) {
            if (!java.lang.reflect.Modifier.isStatic(field.getModifiers()) || field.getName().startsWith("kiln$")
                    || !Registry.class.isAssignableFrom(field.getType())) {
                continue;
            }
            try {
                Registry<?> registry = (Registry<?>) field.get(null);
                if (registry != null && registry.key() != null && !root.containsKey(registry.key().identifier())) {
                    Registry.register(root, registry.key().identifier(), registry);
                }
            } catch (IllegalAccessException | RuntimeException e) {
                // A registry Kiln can't list is one less in the root.
            }
        }
        return root;
    }

    /**
     * A registry a mod makes in the game's own list ({@code BuiltInRegistries.registerSimple}, WorldWeaver's biome
     * codecs, D-272): empty and listed in {@link #REGISTRY} by its key, then filled by the mod's bootstrap.
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static <T> Registry<T> registerSimple(ResourceKey<? extends Registry<T>> key, RegistryBootstrap<T> bootstrap) {
        MappedRegistry<T> registry = new MappedRegistry<>(key);
        Registry root = REGISTRY;
        if (!root.containsKey(key.identifier())) {
            Registry.register(root, key.identifier(), registry);
        }
        // The game runs a registry's bootstrap when it makes its contents, after every class is made: a mod's own static
        // initializer (WorldWeaver's) that makes the registry isn't done yet, and its bootstrap may need the class.
        // So here too it runs after the entrypoint that made the registry (kiln$runBootstraps, from kiln.Loader).
        synchronized (BOOTSTRAPS) {
            BOOTSTRAPS.add(() -> bootstrap.run(registry));
        }
        return registry;
    }

    private static final java.util.List<Runnable> BOOTSTRAPS = new java.util.ArrayList<>();

    /** Kiln's own: the bootstraps of the registries mods made in this entrypoint, run now it has returned (D-272). */
    public static void kiln$runBootstraps() {
        java.util.List<Runnable> now;
        synchronized (BOOTSTRAPS) {
            now = new java.util.ArrayList<>(BOOTSTRAPS);
            BOOTSTRAPS.clear();
        }
        for (Runnable bootstrap : now) {
            bootstrap.run();
        }
    }

    /**
     * Kiln's own: the registries a regeneration puts below {@link #REGISTRY} (Spawn Condition Type, D-272) in it too, and
     * in {@link #LOADERS}: they are made after the root was filled, at class initialization. Called before each
     * entrypoint, when every field is made.
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void kiln$fillRoot() {
        Registry root = REGISTRY;
        for (java.lang.reflect.Field field : BuiltInRegistries.class.getDeclaredFields()) {
            if (!java.lang.reflect.Modifier.isStatic(field.getModifiers()) || field.getName().startsWith("kiln$")
                    || !Registry.class.isAssignableFrom(field.getType())) {
                continue;
            }
            try {
                Registry<?> registry = (Registry<?>) field.get(null);
                if (registry != null && registry != root && registry.key() != null
                        && !root.containsKey(registry.key().identifier())) {
                    Registry.register(root, registry.key().identifier(), registry);
                    LOADERS.put(registry.key().identifier(), () -> registry);
                }
            } catch (IllegalAccessException | RuntimeException e) {
                // A registry Kiln can't list is one less in the root.
            }
        }
    }

    /**
     * Each built-in registry's id, with what gives the registry, as the game's bootstrap list (D-254: GlitchCore walks
     * its ids at start to fire its registry events). After {@link #REGISTRY}: it lists the same registries.
     */
    public static final java.util.Map<Identifier, java.util.function.Supplier<?>> LOADERS = kiln$loaders();

    private static java.util.Map<Identifier, java.util.function.Supplier<?>> kiln$loaders() {
        java.util.Map<Identifier, java.util.function.Supplier<?>> loaders = new java.util.LinkedHashMap<>();
        for (Object registry : REGISTRY) {
            Registry<?> r = (Registry<?>) registry;
            loaders.put(r.key().identifier(), () -> r);
        }
        return loaders;
    }
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    public static void freeze() { kiln.Missing.called("net.minecraft.core.registries.BuiltInRegistries.freeze"); }
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // The game's other registries, empty until a mod registers in them (D-275).
    public static final net.minecraft.core.Registry<com.mojang.serialization.MapCodec<? extends net.minecraft.world.level.storage.loot.providers.score.ScoreboardNameProvider>> LOOT_SCORE_PROVIDER_TYPE = registry("loot_score_provider_type");
    public static final net.minecraft.core.Registry<com.mojang.serialization.MapCodec<? extends net.minecraft.util.valueproviders.FloatProvider>> FLOAT_PROVIDER_TYPE = registry("float_provider_type");
    public static final net.minecraft.core.Registry<com.mojang.serialization.MapCodec<? extends net.minecraft.util.valueproviders.IntProvider>> INT_PROVIDER_TYPE = registry("int_provider_type");
    public static final net.minecraft.core.Registry<com.mojang.serialization.MapCodec<? extends net.minecraft.world.item.enchantment.effects.EnchantmentEntityEffect>> ENCHANTMENT_ENTITY_EFFECT_TYPE = registry("enchantment_entity_effect_type");
    public static final net.minecraft.core.Registry<com.mojang.serialization.MapCodec<? extends net.minecraft.world.item.enchantment.effects.EnchantmentLocationBasedEffect>> ENCHANTMENT_LOCATION_BASED_EFFECT_TYPE = registry("enchantment_location_based_effect_type");
    public static final net.minecraft.core.Registry<com.mojang.serialization.MapCodec<? extends net.minecraft.world.item.enchantment.effects.EnchantmentValueEffect>> ENCHANTMENT_VALUE_EFFECT_TYPE = registry("enchantment_value_effect_type");
    public static final net.minecraft.core.Registry<com.mojang.serialization.MapCodec<? extends net.minecraft.world.item.enchantment.providers.EnchantmentProvider>> ENCHANTMENT_PROVIDER_TYPE = registry("enchantment_provider_type");
    public static final net.minecraft.core.Registry<com.mojang.serialization.MapCodec<? extends net.minecraft.gametest.framework.TestEnvironmentDefinition<?>>> TEST_ENVIRONMENT_DEFINITION_TYPE = registry("test_environment_definition_type");
    public static final net.minecraft.core.Registry<com.mojang.serialization.MapCodec<? extends net.minecraft.gametest.framework.GameTestInstance>> TEST_INSTANCE_TYPE = registry("test_instance_type");
    public static final net.minecraft.core.Registry<com.mojang.serialization.MapCodec<? extends net.minecraft.world.entity.variant.SpawnCondition>> SPAWN_CONDITION_TYPE = registry("spawn_condition_type");
    public static final net.minecraft.core.Registry<com.mojang.serialization.MapCodec<? extends net.minecraft.server.dialog.Dialog>> DIALOG_TYPE = registry("dialog_type");
    public static final net.minecraft.core.Registry<com.mojang.serialization.MapCodec<? extends net.minecraft.server.dialog.action.Action>> DIALOG_ACTION_TYPE = registry("dialog_action_type");
    public static final net.minecraft.core.Registry<com.mojang.serialization.MapCodec<? extends net.minecraft.server.dialog.input.InputControl>> INPUT_CONTROL_TYPE = registry("input_control_type");
    public static final net.minecraft.core.Registry<com.mojang.serialization.MapCodec<? extends net.minecraft.server.dialog.body.DialogBody>> DIALOG_BODY_TYPE = registry("dialog_body_type");
    public static final net.minecraft.core.Registry<com.mojang.serialization.MapCodec<? extends net.minecraft.server.permissions.Permission>> PERMISSION_TYPE = registry("permission_type");
    public static final net.minecraft.core.Registry<com.mojang.serialization.MapCodec<? extends net.minecraft.server.permissions.PermissionCheck>> PERMISSION_CHECK_TYPE = registry("permission_check_type");
    public static final net.minecraft.core.Registry<java.util.function.Consumer<net.minecraft.gametest.framework.GameTestHelper>> TEST_FUNCTION = registry("test_function");
}
