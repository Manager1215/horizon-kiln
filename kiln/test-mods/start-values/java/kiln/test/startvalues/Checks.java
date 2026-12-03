package kiln.test.startvalues;

import com.mojang.serialization.JsonOps;
import com.google.gson.JsonPrimitive;
import java.util.List;
import java.util.Map;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.object.builder.v1.world.poi.PoiHelper;
import net.minecraft.client.InactivityFpsLimit;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.synchronization.ArgumentTypeInfos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagBuilder;
import net.minecraft.tags.TagEntry;
import net.minecraft.util.RandomSource;
import net.minecraft.util.Util;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.npc.villager.VillagerType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ColorCollection;

/**
 * Fails to start unless the game's static values that mods read at start are real (D-254), one family at a time: each
 * was null in Kiln's stand-ins and stopped a mod of the top 300 at start.
 */
public final class Checks implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        // Codecs mods build theirs on (Tom's Storage, Repurposed Structures, Moog's Structure Lib, Villages&Pillages).
        check(Direction.CODEC != null && Direction.Axis.CODEC != null, "Direction's codecs are null");
        check(Direction.CODEC.parse(JsonOps.INSTANCE, new JsonPrimitive("north")).result().orElse(null) == Direction.NORTH,
                "Direction.CODEC doesn't read north");
        check(Direction.CODEC.fieldOf("facing") != null && Direction.CODEC.listOf() != null, "no codec on Direction's");
        check(Direction.Axis.byName("y") == Direction.Axis.Y && Direction.Axis.X.getNegative() == Direction.WEST,
                "Direction.Axis's names or directions are wrong");
        check(Direction.YXZ_AXIS_ORDER.equals(List.of(Direction.Axis.Y, Direction.Axis.X, Direction.Axis.Z)),
                "YXZ_AXIS_ORDER isn't Y X Z");
        check(Direction.stream().count() == 6, "Direction.stream() hasn't the six");

        // The chat colours (Chat Patches).
        check(TextColor.NAMED_COLORS.size() == 16, "NAMED_COLORS hasn't the sixteen chat colours");
        check(TextColor.RED != null && TextColor.RED.getValue() == 0xFF5555, "TextColor.RED isn't the game's red");
        check(TextColor.CODEC.parse(JsonOps.INSTANCE, new JsonPrimitive("#00FF00")).result()
                .map(TextColor::getValue).orElse(-1) == 0x00FF00, "TextColor.CODEC doesn't read #00FF00");
        // The game's two constructors, which Prism's mixin injects into (Legendary Tooltips, D-277).
        check(TextColor.fromRgb(0x123456).serialize().equals("#123456"), "fromRgb isn't an unnamed colour");
        check(hasConstructor(TextColor.class, int.class) && hasConstructor(TextColor.class, int.class, String.class),
                "TextColor hasn't the game's constructors (int) and (int, String)");

        // The rendering classes the rendering-core mods name, made for loading (D-277): they load and draw nothing.
        for (String name : List.of("net.minecraft.client.renderer.fog.FogData",
                "com.mojang.blaze3d.pipeline.TextureTarget", "net.minecraft.client.renderer.state.level.SkyRenderState")) {
            try {
                Class.forName(name, false, Checks.class.getClassLoader());
            } catch (ClassNotFoundException e) {
                check(false, name + " isn't there (D-277)");
            }
        }

        // Collections mods fill at start (Biomes O' Plenty, CreativeCore, GlitchCore): there, and mutable.
        ResourceKey<net.minecraft.world.level.biome.Biome> biome =
                ResourceKey.create(Registries.BIOME, Identifier.fromNamespaceAndPath("kiln_test", "biome"));
        VillagerType.BY_BIOME.put(biome, VillagerType.SWAMP);
        check(VillagerType.BY_BIOME.get(biome) == VillagerType.SWAMP, "BY_BIOME didn't take a mod's biome");
        check(VillagerType.BY_BIOME.size() > 20, "BY_BIOME hasn't the game's biomes");
        check(ArgumentTypeInfos.BY_CLASS != null, "ArgumentTypeInfos.BY_CLASS is null (a generated collection)");
        Map<Identifier, ?> loaders = BuiltInRegistries.LOADERS;
        check(loaders.containsKey(Identifier.withDefaultNamespace("block"))
                && loaders.containsKey(Identifier.withDefaultNamespace("item")), "LOADERS hasn't the block and item registries");

        // Value providers (Serene Seasons via GlitchCore).
        check(ServerLevel.RAIN_DELAY.minInclusive() == 12000 && ServerLevel.RAIN_DELAY.maxInclusive() == 180000,
                "ServerLevel.RAIN_DELAY isn't 12000 to 180000");
        int sample = UniformInt.of(3, 5).sample(RandomSource.create());
        check(sample >= 3 && sample <= 5, "UniformInt.of(3, 5) gave " + sample);

        // Sounds (Sound Physics Remastered).
        check(SoundEvents.GOAT_HORN_SOUND_VARIANTS.size() == 8, "there aren't eight goat horn sounds");

        // Dye colours (Formations).
        List<String> dyes = ColorCollection.kiln$of(name -> name).asList();
        check(dyes.size() == 16 && dyes.get(0).equals("white") && dyes.get(15).equals("black"),
                "ColorCollection.asList() isn't the sixteen in order");

        // A point of interest's states (VillagersPlus).
        check(new PoiType(null, 1, 1).matchingStates().isEmpty(), "a PoiType made with no states has null ones");
        PoiType poi = PoiHelper.register(Identifier.fromNamespaceAndPath("kiln_test", "poi"), 1, 1, Blocks.STONE);
        check(poi.matchingStates().contains(Blocks.STONE.defaultBlockState()), "a mod's PoiType hasn't its block");

        // A tag's lines (Puzzles Lib's configs: Pick Up Notifier).
        List<TagEntry> lines = TagBuilder.create().addElement(Identifier.withDefaultNamespace("stone"))
                .addOptionalTag(Identifier.withDefaultNamespace("logs")).build();
        check(lines.size() == 2 && lines.get(1).toString().equals("#minecraft:logs?"), "TagBuilder.build() is " + lines);

        // An option (FPS Reducer), the system (Puzzle) and an id's file name (Overflowing Bars).
        // The client's options are made after the client entrypoints, as in the game (D-347): a set made the game's way.
        check(new net.minecraft.client.Options(Minecraft.getInstance(), new java.io.File("."))
                        .inactivityFpsLimit().get() == InactivityFpsLimit.AFK,
                "Options.inactivityFpsLimit() isn't AFK");
        check(Util.getPlatform() != null, "Util.getPlatform() is null");
        check(Identifier.withDefaultNamespace("a/b").toDebugFileName().equals("minecraft_a_b"),
                "toDebugFileName() of minecraft:a/b isn't minecraft_a_b");
        // A JSON member read the game's way (AmbientSounds' engine).
        com.google.gson.JsonObject json = net.minecraft.util.GsonHelper.parse("{\"id\": \"minecraft:stone\", \"n\": 3}");
        check(net.minecraft.util.GsonHelper.convertToString(json.get("id"), "id").equals("minecraft:stone")
                && net.minecraft.util.GsonHelper.getAsInt(json, "n") == 3
                && net.minecraft.util.GsonHelper.getAsInt(json, "missing", 7) == 7, "GsonHelper doesn't read a member");
        // Sweep causes "null at" and "missing method: Minecraft" (D-271): what a mod calls at start that was null or missing.
        sweepCauses();
        stragglerCauses();
        top300Causes();
        System.err.println("Kiln Test Start Values: every value is there");
    }

    private static void sweepCauses() {
        // Particle types a mod registers a provider for (five ParticleProviders mods): made, not null.
        check(net.fabricmc.fabric.api.particle.v1.FabricParticleTypes.simple() != null
                && net.fabricmc.fabric.api.particle.v1.FabricParticleTypes.simple(true).getClass() != null,
                "FabricParticleTypes.simple() is null");
        // The pack repository (Simple Voice Chat's family): never null on the client.
        check(Minecraft.getInstance().getResourcePackRepository() != null, "Minecraft.getResourcePackRepository() is null");
        // Game rule categories (Dasik's library): the game's seven, then a mod's.
        check(net.minecraft.world.level.gamerules.GameRuleCategory.MISC != null
                && net.minecraft.world.level.gamerules.GameRuleCategory.kiln$sortOrder().size() >= 7,
                "GameRuleCategory hasn't the game's seven");
        net.minecraft.world.level.gamerules.GameRuleCategory mine =
                net.minecraft.world.level.gamerules.GameRuleCategory.register(Identifier.fromNamespaceAndPath("kiln_test", "rules"));
        check(net.minecraft.world.level.gamerules.GameRuleCategory.kiln$sortOrder().contains(mine),
                "a mod's game rule category isn't in the order");
        // Blocks and items registered by a key or a BlockItemId (Farmer's Delight's family, bedrock-crafter, colored-bricks).
        net.minecraft.references.BlockItemId id = net.minecraft.references.BlockItemId.create("kiln_test", "n48_block");
        net.minecraft.world.level.block.Block block = Blocks.register(id,
                net.minecraft.world.level.block.state.BlockBehaviour.Properties.of());
        check(block != null && BuiltInRegistries.BLOCK.containsKey(id.block().identifier()),
                "Blocks.register(BlockItemId, properties) isn't registered");
        net.minecraft.world.item.Item item = net.minecraft.world.item.Items.registerItem(id, net.minecraft.world.item.Item::new);
        check(item != null && BuiltInRegistries.ITEM.containsKey(id.item().identifier()),
                "Items.registerItem(BlockItemId, make) isn't registered");
        check(Blocks.litBlockEmission(7) != null && Blocks.logProperties(null, null, null) != null
                && Blocks.leavesProperties(net.minecraft.world.level.block.SoundType.GRASS) != null
                && Blocks.wallVariant(Blocks.STONE, true) != null, "the game's Blocks property helpers are missing");
        check(new net.minecraft.world.item.Item.Properties()
                .equippable(net.minecraft.world.entity.EquipmentSlot.HEAD) != null, "Item.Properties.equippable is missing");
        // The game's sound types (carpet-trapdoors, every block built on a set): none null.
        for (var field : net.minecraft.world.level.block.SoundType.class.getFields()) {
            if (field.getType() == net.minecraft.world.level.block.SoundType.class) {
                try {
                    check(field.get(null) != null, "SoundType." + field.getName() + " is null");
                } catch (IllegalAccessException e) {
                    throw new IllegalStateException(e);
                }
            }
        }
        check(net.minecraft.world.level.block.state.properties.BlockSetType.COPPER.soundType() != null
                && net.minecraft.world.level.block.state.properties.BlockSetType.IRON.soundType() != null,
                "a BlockSetType has no sound type");
        // JNA's Platform (Simple Voice Chat's native validator): answers for this system.
        check(com.sun.jna.Platform.isLinux() || com.sun.jna.Platform.isMac() || com.sun.jna.Platform.isWindows(),
                "com.sun.jna.Platform knows no system");
        // The registry lookup a bootstrap reads tags through (Farmer's Delight's knives).
        check(BuiltInRegistries.acquireBootstrapRegistrationLookup(BuiltInRegistries.BLOCK)
                .getOrThrow(net.minecraft.tags.BlockTags.INCORRECT_FOR_WOODEN_TOOL) != null,
                "no lookup of the wooden tool's incorrect blocks");
        // Properties copied the old way (Iron Bookshelves), the runtime mapping namespace (Version World Sorter).
        check(net.minecraft.world.level.block.state.BlockBehaviour.Properties.ofLegacyCopy(Blocks.STONE) != null,
                "Properties.ofLegacyCopy is null");
        check("official".equals(net.fabricmc.loader.api.FabricLoader.getInstance().getMappingResolver()
                .getCurrentRuntimeNamespace()), "FabricLoader has no mapping resolver");
        // An environment attribute a mod builds (Enderscape), an attribute supplier (Easy NPC), a box of positions (Spell Engine).
        check(net.minecraft.world.attribute.EnvironmentAttribute.builder(net.minecraft.world.attribute.AttributeTypes.FLOAT)
                .defaultValue(1.0F).build() != null, "EnvironmentAttribute.Builder.build() is null");
        check(net.minecraft.world.entity.ai.attributes.AttributeSupplier.builder().build() != null,
                "AttributeSupplier.Builder.build() is null");
        check(net.minecraft.core.BlockPos.betweenClosedStream(0, 0, 0, 1, 2, 3).count() == 24
                && net.minecraft.core.BlockPos.betweenClosedStream(new net.minecraft.core.BlockPos(0, 0, 0),
                        new net.minecraft.core.BlockPos(1, 1, 1)).count() == 8, "BlockPos.betweenClosedStream isn't the box");
        // An id mapper mods put their kinds in at start (Thai Alphabet Blocks' tint source).
        check(net.minecraft.client.color.item.ItemTintSources.ID_MAPPER != null, "ItemTintSources.ID_MAPPER is null");
        net.minecraft.world.level.block.entity.BlockEntityType<net.minecraft.world.level.block.entity.BlockEntity> type =
                new net.minecraft.world.level.block.entity.BlockEntityType<>(null, java.util.Set.of());
        type.addValidBlock(Blocks.STONE);
        check(type.isValid(Blocks.STONE.defaultBlockState()), "BlockEntityType.addValidBlock didn't add the block");
        // Block set types mods build doors and plates on (carpet-trapdoors family).
        for (var set : List.of(net.minecraft.world.level.block.state.properties.BlockSetType.COPPER,
                net.minecraft.world.level.block.state.properties.BlockSetType.GOLD,
                net.minecraft.world.level.block.state.properties.BlockSetType.STONE,
                net.minecraft.world.level.block.state.properties.BlockSetType.POLISHED_BLACKSTONE,
                net.minecraft.world.level.block.state.properties.BlockSetType.CHERRY,
                net.minecraft.world.level.block.state.properties.BlockSetType.CRIMSON,
                net.minecraft.world.level.block.state.properties.BlockSetType.WARPED,
                net.minecraft.world.level.block.state.properties.BlockSetType.BAMBOO)) {
            check(set != null && set.doorOpen() != null, "a BlockSetType the game has is null or hasn't its sounds");
        }
        // Collectors, the nil id and the ticker of Util.
        check(java.util.stream.Stream.of(Map.entry("a", 1), Map.entry("b", 2)).collect(Util.toMap()).get("b") == 2,
                "Util.toMap() doesn't collect entries");
        List<Integer> mutable = java.util.stream.Stream.of(1, 2).collect(Util.toMutableList());
        mutable.add(3);
        check(mutable.size() == 3, "Util.toMutableList() isn't mutable");
        check(Util.NIL_UUID.getMostSignificantBits() == 0L && Util.TICKER != null, "Util.NIL_UUID or TICKER is wrong");
        // Stream codecs of 9 and 12 fields (Fabric networking mods) round-trip.
        io.netty.buffer.ByteBuf buf = io.netty.buffer.Unpooled.buffer();
        net.minecraft.network.codec.StreamCodec<io.netty.buffer.ByteBuf, List<Integer>> nine =
                net.minecraft.network.codec.StreamCodec.composite(
                        net.minecraft.network.codec.ByteBufCodecs.VAR_INT, l -> l.get(0),
                        net.minecraft.network.codec.ByteBufCodecs.VAR_INT, l -> l.get(1),
                        net.minecraft.network.codec.ByteBufCodecs.VAR_INT, l -> l.get(2),
                        net.minecraft.network.codec.ByteBufCodecs.VAR_INT, l -> l.get(3),
                        net.minecraft.network.codec.ByteBufCodecs.VAR_INT, l -> l.get(4),
                        net.minecraft.network.codec.ByteBufCodecs.VAR_INT, l -> l.get(5),
                        net.minecraft.network.codec.ByteBufCodecs.VAR_INT, l -> l.get(6),
                        net.minecraft.network.codec.ByteBufCodecs.VAR_INT, l -> l.get(7),
                        net.minecraft.network.codec.ByteBufCodecs.VAR_INT, l -> l.get(8),
                        (a, b, c, d, e, f, g, h, i) -> List.of(a, b, c, d, e, f, g, h, i));
        nine.encode(buf, List.of(1, 2, 3, 4, 5, 6, 7, 8, 9));
        check(nine.decode(buf).equals(List.of(1, 2, 3, 4, 5, 6, 7, 8, 9)), "StreamCodec.composite of 9 doesn't round-trip");
        net.minecraft.network.codec.StreamCodec<io.netty.buffer.ByteBuf, Map<Integer, Integer>> mapCodec =
                net.minecraft.network.codec.ByteBufCodecs.map(java.util.HashMap::new,
                        net.minecraft.network.codec.ByteBufCodecs.VAR_INT, net.minecraft.network.codec.ByteBufCodecs.VAR_INT, 4);
        mapCodec.encode(buf, Map.of(1, 2));
        check(mapCodec.decode(buf).equals(Map.of(1, 2)), "ByteBufCodecs.map(..., max) doesn't round-trip");
    }

    /** A state testing predicate's codec fields: what Lithostitched's predicates build on in a static field. */
    private abstract static class Testing extends net.minecraft.world.level.levelgen.blockpredicates.StateTestingPredicate {
        static com.mojang.serialization.MapCodec<Testing> made() {
            return com.mojang.serialization.codecs.RecordCodecBuilder.mapCodec(
                    i -> stateTestingCodec(i).apply(i, offset -> (Testing) null));
        }
    }

    /** A conditional function's codec fields: what Spell Engine's loot function builds on in a static field. */
    private abstract static class Conditional extends net.minecraft.world.level.storage.loot.functions.LootItemConditionalFunction {
        static com.mojang.serialization.MapCodec<Conditional> made() {
            return com.mojang.serialization.codecs.RecordCodecBuilder.mapCodec(
                    i -> commonFields(i).apply(i, conditions -> (Conditional) null));
        }
    }

    /** The causes of the last stragglers of the sweep (D-272): what the mods' static initializers and entrypoints read. */
    private static void stragglerCauses() {
        // Records of keys the game's constants are made of (Puzzles Lib's tag maps, Farmer's Delight's ids): keys, not nulls.
        check(net.minecraft.tags.BlockItemTags.BUTTONS.block() != null && net.minecraft.tags.BlockItemTags.BUTTONS.item() != null
                && net.minecraft.tags.BlockItemTags.BUTTONS.block().getTranslationKey().equals("tag.block.minecraft.buttons"),
                "BlockItemTags.BUTTONS hasn't its tags");
        check(net.minecraft.references.BlockItemIds.PUMPKIN.block() != null
                && net.minecraft.references.BlockItemIds.PUMPKIN.item() != null, "BlockItemIds.PUMPKIN hasn't its keys");
        check(net.minecraft.references.BlockIds.WATER == ResourceKey.create(Registries.BLOCK, Identifier.withDefaultNamespace("water")),
                "BlockIds.WATER isn't the water block's key");
        // A game block entity type a mod adds its blocks to (Farmer's Delight's signs).
        var sign = net.minecraft.world.level.block.entity.BlockEntityTypes.SIGN;
        check(sign != null, "BlockEntityTypes.SIGN is null");
        sign.addValidBlock(Blocks.STONE);
        check(sign.isValid(Blocks.STONE.defaultBlockState()), "the sign type took no block");
        // A registry a mod makes in the game's list (WorldWeaver's), the game's own registries by the ids Registries gives (Balm).
        ResourceKey<net.minecraft.core.Registry<Object>> things =
                ResourceKey.createRegistryKey(Identifier.fromNamespaceAndPath("kiln_test", "things"));
        net.minecraft.core.Registry<Object> made = BuiltInRegistries.registerSimple(things, registry -> null);
        check(made != null && made.key() == things && BuiltInRegistries.REGISTRY.getValue(things.identifier()) == made,
                "BuiltInRegistries.registerSimple makes no registry");
        check(BuiltInRegistries.REGISTRY.getValue(Registries.FEATURE_TYPE.identifier()) != null,
                "the feature types' registry isn't listed by its key");
        // A game rule a mod makes by Fabric's builder, started by reflection (Always Drop Loot).
        net.minecraft.world.level.gamerules.GameRuleCategory misc = net.minecraft.world.level.gamerules.GameRuleCategory.MISC;
        check(net.fabricmc.fabric.api.gamerule.v1.GameRuleBuilder.forDouble(1.5).category(misc)
                        .buildAndRegister(Identifier.fromNamespaceAndPath("kiln_test", "double")) != null
                && net.fabricmc.fabric.api.gamerule.v1.GameRuleBuilder.forBoolean(true)
                        .buildAndRegister(Identifier.fromNamespaceAndPath("kiln_test", "bool")) != null
                && net.fabricmc.fabric.api.gamerule.v1.GameRuleBuilder.forInteger(3)
                        .buildAndRegister(Identifier.fromNamespaceAndPath("kiln_test", "int")) != null,
                "GameRuleBuilder makes no rule");
        // The launch arguments (FrozenLib reads them), a note block sound a mod adds (Enderscape), the origin (block predicates).
        check(net.fabricmc.loader.api.FabricLoader.getInstance().getLaunchArguments(true) != null, "no launch arguments");
        check(net.minecraft.world.level.block.state.properties.NoteBlockInstrument.valueOf("ENDERSCAPE_SYNTH_BASS").isTunable(),
                "no ENDERSCAPE_SYNTH_BASS");
        check(net.minecraft.core.Vec3i.ZERO != null, "Vec3i.ZERO is null");
        // The codec fields of predicates and functions (Lithostitched, Spell Engine): a codec, not a null that stops the start.
        check(Testing.made() != null, "StateTestingPredicate.stateTestingCodec is null");
        check(Conditional.made() != null, "LootItemConditionalFunction.commonFields is null");
    }

    /** Start causes of the top 300 (D-281): a style's codec, a game block's properties, the game's mob categories. */
    private static void top300Causes() {
        // A style written and read back (Enchantment Descriptions' config, by Prickle).
        net.minecraft.network.chat.Style style = net.minecraft.network.chat.Style.EMPTY
                .withColor(net.minecraft.ChatFormatting.RED).withBold(true);
        var written = net.minecraft.network.chat.Style.Serializer.CODEC.encodeStart(JsonOps.INSTANCE, style).getOrThrow();
        check(written.isJsonObject() && written.getAsJsonObject().get("color").getAsString().equals("red")
                && net.minecraft.network.chat.Style.Serializer.CODEC.parse(JsonOps.INSTANCE, written).getOrThrow().equals(style),
                "Style.Serializer.CODEC doesn't write and read a style: " + written);
        // A mod's block on a game block keeps the game's properties (Lootr's shulker box, a mod's stem).
        var box = new net.minecraft.world.level.block.ShulkerBoxBlock(null,
                net.minecraft.world.level.block.state.BlockBehaviour.Properties.of().setId(
                        ResourceKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath("kiln_test", "box"))));
        check(box.defaultBlockState().setValue(net.minecraft.world.level.block.ShulkerBoxBlock.FACING, Direction.UP)
                .getValue(net.minecraft.world.level.block.ShulkerBoxBlock.FACING) == Direction.UP,
                "a ShulkerBoxBlock hasn't its facing");
        // The tints a mod gives its blocks (Tom's Simple Storage): kept, though not drawn.
        net.fabricmc.fabric.api.client.rendering.v1.BlockColorRegistry.register((state, level, pos, tints) -> tints.add(1), box);
        check(net.fabricmc.fabric.api.client.rendering.v1.BlockColorRegistry.getFactory(box.defaultBlockState()) != null,
                "BlockColorRegistry keeps no factory");
        // The mob categories by the game's constructor and numbers (ServerCore's Mixin into it).
        check(net.minecraft.world.entity.MobCategory.MONSTER.getMaxInstancesPerChunk() == 70
                && net.minecraft.world.entity.MobCategory.WATER_AMBIENT.getDespawnDistance() == 64
                && hasConstructor(net.minecraft.world.entity.MobCategory.class, String.class, int.class, String.class,
                        String.class, int.class, boolean.class, boolean.class, int.class),
                "MobCategory hasn't the game's numbers or constructor");
        // The game's suspicious sand is its own class (Lootr casts it).
        check(net.minecraft.world.level.block.Blocks.SUSPICIOUS_SAND instanceof net.minecraft.world.level.block.BrushableBlock,
                "the suspicious sand isn't a BrushableBlock");
        // Fabric's permission check by name gives no answer, and the mod falls back (ServerCore's commands).
        check(net.fabricmc.fabric.api.permission.v1.PermissionContextOwner.class.isAssignableFrom(
                        net.minecraft.commands.CommandSourceStack.class)
                && net.fabricmc.fabric.api.util.TriState.DEFAULT.orElse(true)
                && !net.fabricmc.fabric.api.util.TriState.of(false).orElse(true)
                && net.fabricmc.fabric.api.util.TriState.of((Boolean) null) == net.fabricmc.fabric.api.util.TriState.DEFAULT,
                "CommandSourceStack has no permission check, or TriState doesn't answer as Fabric's");
        // A mod's shulker box state extends the game's (Lootr's client).
        check(new net.minecraft.client.renderer.blockentity.state.ShulkerBoxRenderState().direction == Direction.NORTH,
                "ShulkerBoxRenderState hasn't the game's facing");
        // The level's end hands a pose and a collector (Tom's Storage pushes the pose and submits outlines).
        boolean[] handed = new boolean[1];
        net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents.END_MAIN.register(context ->
                handed[0] = context.poseStack() != null && context.submitNodeCollector() != null);
        net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents.kiln$frame();
        check(handed[0], "END_MAIN's context has no pose or no collector");
        // The game's empty registry access makes serialization contexts (spark's chat replies).
        check(net.minecraft.core.RegistryAccess.EMPTY != null
                && net.minecraft.core.RegistryAccess.EMPTY.createSerializationContext(JsonOps.INSTANCE) != null
                && net.minecraft.core.RegistryAccess.EMPTY.lookup(Registries.BLOCK).isEmpty(),
                "RegistryAccess.EMPTY isn't an empty access");
        // The empty pot has no sherds, not null sides (Lootr's pot).
        check(net.minecraft.world.level.block.entity.PotDecorations.EMPTY.back().isEmpty()
                && new net.minecraft.client.renderer.blockentity.state.DecoratedPotRenderState().decorations != null,
                "PotDecorations.EMPTY has null sides");
    }

    private static boolean hasConstructor(Class<?> type, Class<?>... parameters) {
        try {
            type.getDeclaredConstructor(parameters);
            return true;
        } catch (NoSuchMethodException e) {
            return false;
        }
    }

    private static void check(boolean ok, String what) {
        if (!ok) {
            throw new IllegalStateException("start value: " + what);
        }
    }
}
