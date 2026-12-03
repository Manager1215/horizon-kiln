package net.minecraft.world.level.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

/**
 * Kiln's stand-in for {@code Blocks}: air and a few of the game's blocks mods name, registered in {@code
 * BuiltInRegistries.BLOCK} as vanilla's are, each as its own class where Kiln writes it (a crop, a door). The rest of the game's come from its prepared resources (when the game
 * said where they are); any other block Kiln makes by id when it meets it.
 */
public final class Blocks {
    public static final Block AIR = register("air");
    public static final Block CAVE_AIR = register("cave_air");
    public static final Block VOID_AIR = register("void_air");
    public static final Block STONE = register("stone");
    public static final Block COBBLESTONE = register("cobblestone");
    public static final Block DIRT = register("dirt");
    public static final Block GRASS_BLOCK = register("grass_block");
    public static final Block FARMLAND = register("farmland");
    public static final Block GLOWSTONE = register("glowstone");
    public static final Block SAND = register("sand");
    public static final Block WATER = register("water", p -> new LiquidBlock(Fluids.WATER, p));
    public static final Block LAVA = register("lava", p -> new LiquidBlock(Fluids.LAVA, p));
    public static final Block SPONGE = register("sponge");
    public static final Block WET_SPONGE = register("wet_sponge");
    public static final Block ICE = register("ice");
    public static final Block PACKED_ICE = register("packed_ice");
    public static final Block BLUE_ICE = register("blue_ice");
    public static final Block FROSTED_ICE = register("frosted_ice");
    public static final Block WHEAT = register("wheat", p -> new CropBlock(p.sound(SoundType.CROP)));
    public static final Block CARROTS = register("carrots", p -> new CropBlock(p.sound(SoundType.CROP)));
    public static final Block POTATOES = register("potatoes", p -> new CropBlock(p.sound(SoundType.CROP)));
    public static final Block BEETROOTS = register("beetroots", p -> new BeetrootBlock(p.sound(SoundType.CROP)));
    public static final Block TORCHFLOWER_CROP = register("torchflower_crop",
            p -> new TorchflowerCropBlock(p.sound(SoundType.CROP)));
    public static final Block PITCHER_CROP = register("pitcher_crop",
            p -> new PitcherCropBlock(p.sound(SoundType.CROP)));
    public static final Block SUGAR_CANE = register("sugar_cane", p -> new SugarCaneBlock(p.sound(SoundType.GRASS)));
    public static final Block OAK_DOOR = register("oak_door",
            p -> kiln.GameBlocks.door(Identifier.withDefaultNamespace("oak_door"), p, BlockSetType.OAK));
    public static final Block IRON_DOOR = register("iron_door",
            p -> kiln.GameBlocks.door(Identifier.withDefaultNamespace("iron_door"), p, BlockSetType.IRON));
    public static final Block ANVIL = register("anvil");
    public static final Block CHIPPED_ANVIL = register("chipped_anvil");
    public static final Block DAMAGED_ANVIL = register("damaged_anvil");
    public static final Block NETHER_WART = register("nether_wart");
    public static final Block COCOA = register("cocoa");
    public static final Block CHORUS_FLOWER = register("chorus_flower");
    public static final Block PUMPKIN = register("pumpkin");
    public static final Block MELON_STEM = register("melon_stem");
    public static final Block PUMPKIN_STEM = register("pumpkin_stem");
    public static final Block ATTACHED_MELON_STEM = register("attached_melon_stem");
    public static final Block ATTACHED_PUMPKIN_STEM = register("attached_pumpkin_stem");
    public static final Block BAMBOO = register("bamboo");
    public static final Block KELP = register("kelp");
    public static final Block KELP_PLANT = register("kelp_plant");
    public static final Block TWISTING_VINES = register("twisting_vines");
    public static final Block WEEPING_VINES = register("weeping_vines");

    private Blocks() {}

    /** Kiln's own: the blocks above are registered (this class loaded) before Kiln looks one up by id. */
    static void kiln$load() {}

    /** The game's block {@code name}, as its own class where Kiln has it (by the game's data, else plain). */
    private static Block register(String name) {
        Identifier id = Identifier.withDefaultNamespace(name);
        return register(name, p -> kiln.GameBlocks.make(id, p));
    }

    /** The game's block {@code name}: the one the registry holds, else made by the game's data. */
    private static Block game(String name) {
        return Block.kiln$byId("minecraft:" + name);
    }

    private static Block register(String name, java.util.function.Function<BlockBehaviour.Properties, Block> make) {
        Identifier id = Identifier.withDefaultNamespace(name);
        return Registry.register(BuiltInRegistries.BLOCK, id,
                make.apply(BlockBehaviour.Properties.of().setId(ResourceKey.create(Registries.BLOCK, id))));
    }

    /**
     * The game's registering of a block (a mod reaches it through Fabric's access widener): the block {@code make}
     * gives from the properties with their id set, registered under {@code key}.
     */
    public static Block register(ResourceKey<Block> key, java.util.function.Function<BlockBehaviour.Properties, Block> make,
            BlockBehaviour.Properties properties) {
        return Registry.register(BuiltInRegistries.BLOCK, key, make.apply(properties.setId(key)));
    }

    public static Block register(ResourceKey<Block> key, BlockBehaviour.Properties properties) {
        return register(key, Block::new, properties);
    }

    public static Block register(net.minecraft.references.BlockItemId id,
            java.util.function.Function<BlockBehaviour.Properties, Block> make, BlockBehaviour.Properties properties) {
        return register(id.block(), make, properties);
    }

    public static Block register(net.minecraft.references.BlockItemId id, BlockBehaviour.Properties properties) {
        return register(id.block(), Block::new, properties);
    }

    // What a recipe viewer (JEI) names (D-152).
    public static final Block BLAST_FURNACE = register("blast_furnace");
    public static final Block BREWING_STAND = register("brewing_stand");
    public static final Block CAMPFIRE = register("campfire");
    public static final Block COMPOSTER = register("composter");
    public static final Block CRAFTER = register("crafter");
    public static final Block FURNACE = register("furnace");
    public static final Block GRINDSTONE = register("grindstone");
    public static final Block SMITHING_TABLE = register("smithing_table");
    public static final Block SMOKER = register("smoker");
    public static final Block SOUL_CAMPFIRE = register("soul_campfire");
    public static final Block STONECUTTER = register("stonecutter");
    // What mods' recipe viewer plugins name as their stations (D-165).
    public static final Block FLETCHING_TABLE = register("fletching_table");
    // Every other game block, by its id in the game's resources (D-165): what mods' recipe viewer plugins name
    // as their stations, icons and examples. Each is the one the registry holds, made as Kiln meets it.
    public static final Block ACACIA_BUTTON = game("acacia_button");
    public static final Block ACACIA_DOOR = game("acacia_door");
    public static final Block ACACIA_FENCE = game("acacia_fence");
    public static final Block ACACIA_FENCE_GATE = game("acacia_fence_gate");
    public static final Block ACACIA_HANGING_SIGN = game("acacia_hanging_sign");
    public static final Block ACACIA_LEAVES = game("acacia_leaves");
    public static final Block ACACIA_LOG = game("acacia_log");
    public static final Block ACACIA_PLANKS = game("acacia_planks");
    public static final Block ACACIA_PRESSURE_PLATE = game("acacia_pressure_plate");
    public static final Block ACACIA_SAPLING = game("acacia_sapling");
    public static final Block ACACIA_SHELF = game("acacia_shelf");
    public static final Block ACACIA_SIGN = game("acacia_sign");
    public static final Block ACACIA_SLAB = game("acacia_slab");
    public static final Block ACACIA_STAIRS = game("acacia_stairs");
    public static final Block ACACIA_TRAPDOOR = game("acacia_trapdoor");
    public static final Block ACACIA_WALL_HANGING_SIGN = game("acacia_wall_hanging_sign");
    public static final Block ACACIA_WALL_SIGN = game("acacia_wall_sign");
    public static final Block ACACIA_WOOD = game("acacia_wood");
    public static final Block ACTIVATOR_RAIL = game("activator_rail");
    public static final Block ALLIUM = game("allium");
    public static final Block AMETHYST_BLOCK = game("amethyst_block");
    public static final Block AMETHYST_CLUSTER = game("amethyst_cluster");
    public static final Block ANCIENT_DEBRIS = game("ancient_debris");
    public static final Block ANDESITE = game("andesite");
    public static final Block ANDESITE_SLAB = game("andesite_slab");
    public static final Block ANDESITE_STAIRS = game("andesite_stairs");
    public static final Block ANDESITE_WALL = game("andesite_wall");
    public static final Block AZALEA = game("azalea");
    public static final Block AZALEA_LEAVES = game("azalea_leaves");
    public static final Block AZURE_BLUET = game("azure_bluet");
    public static final Block BAMBOO_BLOCK = game("bamboo_block");
    public static final Block BAMBOO_BUTTON = game("bamboo_button");
    public static final Block BAMBOO_DOOR = game("bamboo_door");
    public static final Block BAMBOO_FENCE = game("bamboo_fence");
    public static final Block BAMBOO_FENCE_GATE = game("bamboo_fence_gate");
    public static final Block BAMBOO_HANGING_SIGN = game("bamboo_hanging_sign");
    public static final Block BAMBOO_MOSAIC = game("bamboo_mosaic");
    public static final Block BAMBOO_MOSAIC_SLAB = game("bamboo_mosaic_slab");
    public static final Block BAMBOO_MOSAIC_STAIRS = game("bamboo_mosaic_stairs");
    public static final Block BAMBOO_PLANKS = game("bamboo_planks");
    public static final Block BAMBOO_PRESSURE_PLATE = game("bamboo_pressure_plate");
    public static final Block BAMBOO_SAPLING = game("bamboo_sapling");
    public static final Block BAMBOO_SHELF = game("bamboo_shelf");
    public static final Block BAMBOO_SIGN = game("bamboo_sign");
    public static final Block BAMBOO_SLAB = game("bamboo_slab");
    public static final Block BAMBOO_STAIRS = game("bamboo_stairs");
    public static final Block BAMBOO_TRAPDOOR = game("bamboo_trapdoor");
    public static final Block BAMBOO_WALL_HANGING_SIGN = game("bamboo_wall_hanging_sign");
    public static final Block BAMBOO_WALL_SIGN = game("bamboo_wall_sign");
    public static final Block BARREL = game("barrel");
    public static final Block BARRIER = game("barrier");
    public static final Block BASALT = game("basalt");
    public static final Block BEACON = game("beacon");
    public static final Block BEE_NEST = game("bee_nest");
    public static final Block BEEHIVE = game("beehive");
    public static final Block BELL = game("bell");
    public static final Block BIG_DRIPLEAF = game("big_dripleaf");
    public static final Block BIG_DRIPLEAF_STEM = game("big_dripleaf_stem");
    public static final Block BIRCH_BUTTON = game("birch_button");
    public static final Block BIRCH_DOOR = game("birch_door");
    public static final Block BIRCH_FENCE = game("birch_fence");
    public static final Block BIRCH_FENCE_GATE = game("birch_fence_gate");
    public static final Block BIRCH_HANGING_SIGN = game("birch_hanging_sign");
    public static final Block BIRCH_LEAVES = game("birch_leaves");
    public static final Block BIRCH_LOG = game("birch_log");
    public static final Block BIRCH_PLANKS = game("birch_planks");
    public static final Block BIRCH_PRESSURE_PLATE = game("birch_pressure_plate");
    public static final Block BIRCH_SAPLING = game("birch_sapling");
    public static final Block BIRCH_SHELF = game("birch_shelf");
    public static final Block BIRCH_SIGN = game("birch_sign");
    public static final Block BIRCH_SLAB = game("birch_slab");
    public static final Block BIRCH_STAIRS = game("birch_stairs");
    public static final Block BIRCH_TRAPDOOR = game("birch_trapdoor");
    public static final Block BIRCH_WALL_HANGING_SIGN = game("birch_wall_hanging_sign");
    public static final Block BIRCH_WALL_SIGN = game("birch_wall_sign");
    public static final Block BIRCH_WOOD = game("birch_wood");
    public static final Block BLACK_BANNER = game("black_banner");
    public static final Block BLACK_BED = game("black_bed");
    public static final Block BLACK_CANDLE = game("black_candle");
    public static final Block BLACK_CANDLE_CAKE = game("black_candle_cake");
    public static final Block BLACK_CARPET = game("black_carpet");
    public static final Block BLACK_CONCRETE = game("black_concrete");
    public static final Block BLACK_CONCRETE_POWDER = game("black_concrete_powder");
    public static final Block BLACK_CONCRETE_SLAB = game("black_concrete_slab");
    public static final Block BLACK_CONCRETE_STAIRS = game("black_concrete_stairs");
    public static final Block BLACK_GLAZED_TERRACOTTA = game("black_glazed_terracotta");
    public static final Block BLACK_SHULKER_BOX = game("black_shulker_box");
    public static final Block BLACK_STAINED_GLASS = game("black_stained_glass");
    public static final Block BLACK_STAINED_GLASS_PANE = game("black_stained_glass_pane");
    public static final Block BLACK_TERRACOTTA = game("black_terracotta");
    public static final Block BLACK_WALL_BANNER = game("black_wall_banner");
    public static final Block BLACK_WOOL = game("black_wool");
    public static final Block BLACK_WOOL_SLAB = game("black_wool_slab");
    public static final Block BLACK_WOOL_STAIRS = game("black_wool_stairs");
    public static final Block BLACKSTONE_SLAB = game("blackstone_slab");
    public static final Block BLACKSTONE_STAIRS = game("blackstone_stairs");
    public static final Block BLACKSTONE_WALL = game("blackstone_wall");
    public static final Block BLUE_BANNER = game("blue_banner");
    public static final Block BLUE_BED = game("blue_bed");
    public static final Block BLUE_CANDLE = game("blue_candle");
    public static final Block BLUE_CANDLE_CAKE = game("blue_candle_cake");
    public static final Block BLUE_CARPET = game("blue_carpet");
    public static final Block BLUE_CONCRETE = game("blue_concrete");
    public static final Block BLUE_CONCRETE_POWDER = game("blue_concrete_powder");
    public static final Block BLUE_CONCRETE_SLAB = game("blue_concrete_slab");
    public static final Block BLUE_CONCRETE_STAIRS = game("blue_concrete_stairs");
    public static final Block BLUE_GLAZED_TERRACOTTA = game("blue_glazed_terracotta");
    public static final Block BLUE_ORCHID = game("blue_orchid");
    public static final Block BLUE_SHULKER_BOX = game("blue_shulker_box");
    public static final Block BLUE_STAINED_GLASS = game("blue_stained_glass");
    public static final Block BLUE_STAINED_GLASS_PANE = game("blue_stained_glass_pane");
    public static final Block BLUE_TERRACOTTA = game("blue_terracotta");
    public static final Block BLUE_WALL_BANNER = game("blue_wall_banner");
    public static final Block BLUE_WOOL = game("blue_wool");
    public static final Block BLUE_WOOL_SLAB = game("blue_wool_slab");
    public static final Block BLUE_WOOL_STAIRS = game("blue_wool_stairs");
    public static final Block BONE_BLOCK = game("bone_block");
    public static final Block BOOKSHELF = game("bookshelf");
    public static final Block BRAIN_CORAL = game("brain_coral");
    public static final Block BRAIN_CORAL_BLOCK = game("brain_coral_block");
    public static final Block BRAIN_CORAL_FAN = game("brain_coral_fan");
    public static final Block BRAIN_CORAL_WALL_FAN = game("brain_coral_wall_fan");
    public static final Block BRICK_SLAB = game("brick_slab");
    public static final Block BRICK_STAIRS = game("brick_stairs");
    public static final Block BRICK_WALL = game("brick_wall");
    public static final Block BRICKS = game("bricks");
    public static final Block BROWN_BANNER = game("brown_banner");
    public static final Block BROWN_BED = game("brown_bed");
    public static final Block BROWN_CANDLE = game("brown_candle");
    public static final Block BROWN_CANDLE_CAKE = game("brown_candle_cake");
    public static final Block BROWN_CARPET = game("brown_carpet");
    public static final Block BROWN_CONCRETE = game("brown_concrete");
    public static final Block BROWN_CONCRETE_POWDER = game("brown_concrete_powder");
    public static final Block BROWN_CONCRETE_SLAB = game("brown_concrete_slab");
    public static final Block BROWN_CONCRETE_STAIRS = game("brown_concrete_stairs");
    public static final Block BROWN_GLAZED_TERRACOTTA = game("brown_glazed_terracotta");
    public static final Block BROWN_MUSHROOM = game("brown_mushroom");
    public static final Block BROWN_MUSHROOM_BLOCK = game("brown_mushroom_block");
    public static final Block BROWN_SHULKER_BOX = game("brown_shulker_box");
    public static final Block BROWN_STAINED_GLASS = game("brown_stained_glass");
    public static final Block BROWN_STAINED_GLASS_PANE = game("brown_stained_glass_pane");
    public static final Block BROWN_TERRACOTTA = game("brown_terracotta");
    public static final Block BROWN_WALL_BANNER = game("brown_wall_banner");
    public static final Block BROWN_WOOL = game("brown_wool");
    public static final Block BROWN_WOOL_SLAB = game("brown_wool_slab");
    public static final Block BROWN_WOOL_STAIRS = game("brown_wool_stairs");
    public static final Block BUBBLE_COLUMN = game("bubble_column");
    public static final Block BUBBLE_CORAL = game("bubble_coral");
    public static final Block BUBBLE_CORAL_BLOCK = game("bubble_coral_block");
    public static final Block BUBBLE_CORAL_FAN = game("bubble_coral_fan");
    public static final Block BUBBLE_CORAL_WALL_FAN = game("bubble_coral_wall_fan");
    public static final Block BUDDING_AMETHYST = game("budding_amethyst");
    public static final Block BUSH = game("bush");
    public static final Block CACTUS_FLOWER = game("cactus_flower");
    public static final Block CAKE = game("cake");
    public static final Block CALCITE = game("calcite");
    public static final Block CALIBRATED_SCULK_SENSOR = game("calibrated_sculk_sensor");
    public static final Block CANDLE = game("candle");
    public static final Block CANDLE_CAKE = game("candle_cake");
    public static final Block CARTOGRAPHY_TABLE = game("cartography_table");
    public static final Block CARVED_PUMPKIN = game("carved_pumpkin");
    public static final Block CAVE_VINES = game("cave_vines");
    public static final Block CAVE_VINES_PLANT = game("cave_vines_plant");
    public static final Block CHAIN_COMMAND_BLOCK = game("chain_command_block");
    public static final Block CHERRY_BUTTON = game("cherry_button");
    public static final Block CHERRY_DOOR = game("cherry_door");
    public static final Block CHERRY_FENCE = game("cherry_fence");
    public static final Block CHERRY_FENCE_GATE = game("cherry_fence_gate");
    public static final Block CHERRY_HANGING_SIGN = game("cherry_hanging_sign");
    public static final Block CHERRY_LEAVES = game("cherry_leaves");
    public static final Block CHERRY_LOG = game("cherry_log");
    public static final Block CHERRY_PLANKS = game("cherry_planks");
    public static final Block CHERRY_PRESSURE_PLATE = game("cherry_pressure_plate");
    public static final Block CHERRY_SAPLING = game("cherry_sapling");
    public static final Block CHERRY_SHELF = game("cherry_shelf");
    public static final Block CHERRY_SIGN = game("cherry_sign");
    public static final Block CHERRY_SLAB = game("cherry_slab");
    public static final Block CHERRY_STAIRS = game("cherry_stairs");
    public static final Block CHERRY_TRAPDOOR = game("cherry_trapdoor");
    public static final Block CHERRY_WALL_HANGING_SIGN = game("cherry_wall_hanging_sign");
    public static final Block CHERRY_WALL_SIGN = game("cherry_wall_sign");
    public static final Block CHERRY_WOOD = game("cherry_wood");
    public static final Block CHEST = game("chest");
    public static final Block CHISELED_BOOKSHELF = game("chiseled_bookshelf");
    public static final Block CHISELED_CINNABAR = game("chiseled_cinnabar");
    public static final net.minecraft.world.level.block.WeatheringCopperCollection<net.minecraft.world.level.block.Block> CHISELED_COPPER = kiln.Constants.copperBlocks("chiseled_copper");
    public static final Block CHISELED_DEEPSLATE = game("chiseled_deepslate");
    public static final Block CHISELED_NETHER_BRICKS = game("chiseled_nether_bricks");
    public static final Block CHISELED_POLISHED_BLACKSTONE = game("chiseled_polished_blackstone");
    public static final Block CHISELED_QUARTZ_BLOCK = game("chiseled_quartz_block");
    public static final Block CHISELED_RED_SANDSTONE = game("chiseled_red_sandstone");
    public static final Block CHISELED_RESIN_BRICKS = game("chiseled_resin_bricks");
    public static final Block CHISELED_SANDSTONE = game("chiseled_sandstone");
    public static final Block CHISELED_STONE_BRICKS = game("chiseled_stone_bricks");
    public static final Block CHISELED_SULFUR = game("chiseled_sulfur");
    public static final Block CHISELED_TUFF = game("chiseled_tuff");
    public static final Block CHISELED_TUFF_BRICKS = game("chiseled_tuff_bricks");
    public static final Block CHORUS_PLANT = game("chorus_plant");
    public static final Block CINNABAR = game("cinnabar");
    public static final Block CINNABAR_BRICK_SLAB = game("cinnabar_brick_slab");
    public static final Block CINNABAR_BRICK_STAIRS = game("cinnabar_brick_stairs");
    public static final Block CINNABAR_BRICK_WALL = game("cinnabar_brick_wall");
    public static final Block CINNABAR_BRICKS = game("cinnabar_bricks");
    public static final Block CINNABAR_SLAB = game("cinnabar_slab");
    public static final Block CINNABAR_STAIRS = game("cinnabar_stairs");
    public static final Block CINNABAR_WALL = game("cinnabar_wall");
    public static final Block CLAY = game("clay");
    public static final Block CLOSED_EYEBLOSSOM = game("closed_eyeblossom");
    public static final Block COAL_BLOCK = game("coal_block");
    public static final Block COAL_ORE = game("coal_ore");
    public static final Block COARSE_DIRT = game("coarse_dirt");
    public static final Block COBBLED_DEEPSLATE = game("cobbled_deepslate");
    public static final Block COBBLED_DEEPSLATE_SLAB = game("cobbled_deepslate_slab");
    public static final Block COBBLED_DEEPSLATE_STAIRS = game("cobbled_deepslate_stairs");
    public static final Block COBBLED_DEEPSLATE_WALL = game("cobbled_deepslate_wall");
    public static final Block COBBLESTONE_SLAB = game("cobblestone_slab");
    public static final Block COBBLESTONE_STAIRS = game("cobblestone_stairs");
    public static final Block COBBLESTONE_WALL = game("cobblestone_wall");
    public static final Block COBWEB = game("cobweb");
    public static final Block COMMAND_BLOCK = game("command_block");
    public static final Block COMPARATOR = game("comparator");
    public static final Block CONDUIT = game("conduit");
    public static final net.minecraft.world.level.block.WeatheringCopperCollection<net.minecraft.world.level.block.Block> COPPER_BARS = kiln.Constants.copperBlocks("copper_bars");
    public static final net.minecraft.world.level.block.WeatheringCopperCollection<net.minecraft.world.level.block.Block> COPPER_BULB = kiln.Constants.copperBlocks("copper_bulb");
    public static final net.minecraft.world.level.block.WeatheringCopperCollection<net.minecraft.world.level.block.Block> COPPER_CHAIN = kiln.Constants.copperBlocks("copper_chain");
    public static final net.minecraft.world.level.block.WeatheringCopperCollection<net.minecraft.world.level.block.Block> COPPER_CHEST = kiln.Constants.copperBlocks("copper_chest");
    public static final net.minecraft.world.level.block.WeatheringCopperCollection<net.minecraft.world.level.block.Block> COPPER_DOOR = kiln.Constants.copperBlocks("copper_door");
    public static final net.minecraft.world.level.block.WeatheringCopperCollection<net.minecraft.world.level.block.Block> COPPER_GOLEM_STATUE = kiln.Constants.copperBlocks("copper_golem_statue");
    public static final net.minecraft.world.level.block.WeatheringCopperCollection<net.minecraft.world.level.block.Block> COPPER_GRATE = kiln.Constants.copperBlocks("copper_grate");
    public static final net.minecraft.world.level.block.WeatheringCopperCollection<net.minecraft.world.level.block.Block> COPPER_LANTERN = kiln.Constants.copperBlocks("copper_lantern");
    public static final Block COPPER_ORE = game("copper_ore");
    public static final Block COPPER_TORCH = game("copper_torch");
    public static final net.minecraft.world.level.block.WeatheringCopperCollection<net.minecraft.world.level.block.Block> COPPER_TRAPDOOR = kiln.Constants.copperBlocks("copper_trapdoor");
    public static final Block COPPER_WALL_TORCH = game("copper_wall_torch");
    public static final Block CORNFLOWER = game("cornflower");
    public static final Block CRACKED_DEEPSLATE_BRICKS = game("cracked_deepslate_bricks");
    public static final Block CRACKED_DEEPSLATE_TILES = game("cracked_deepslate_tiles");
    public static final Block CRACKED_NETHER_BRICKS = game("cracked_nether_bricks");
    public static final Block CRACKED_POLISHED_BLACKSTONE_BRICKS = game("cracked_polished_blackstone_bricks");
    public static final Block CRACKED_STONE_BRICKS = game("cracked_stone_bricks");
    public static final Block CREAKING_HEART = game("creaking_heart");
    public static final Block CREEPER_HEAD = game("creeper_head");
    public static final Block CREEPER_WALL_HEAD = game("creeper_wall_head");
    public static final Block CRIMSON_BUTTON = game("crimson_button");
    public static final Block CRIMSON_DOOR = game("crimson_door");
    public static final Block CRIMSON_FENCE = game("crimson_fence");
    public static final Block CRIMSON_FENCE_GATE = game("crimson_fence_gate");
    public static final Block CRIMSON_FUNGUS = game("crimson_fungus");
    public static final Block CRIMSON_HANGING_SIGN = game("crimson_hanging_sign");
    public static final Block CRIMSON_HYPHAE = game("crimson_hyphae");
    public static final Block CRIMSON_NYLIUM = game("crimson_nylium");
    public static final Block CRIMSON_PLANKS = game("crimson_planks");
    public static final Block CRIMSON_PRESSURE_PLATE = game("crimson_pressure_plate");
    public static final Block CRIMSON_ROOTS = game("crimson_roots");
    public static final Block CRIMSON_SHELF = game("crimson_shelf");
    public static final Block CRIMSON_SIGN = game("crimson_sign");
    public static final Block CRIMSON_SLAB = game("crimson_slab");
    public static final Block CRIMSON_STAIRS = game("crimson_stairs");
    public static final Block CRIMSON_STEM = game("crimson_stem");
    public static final Block CRIMSON_TRAPDOOR = game("crimson_trapdoor");
    public static final Block CRIMSON_WALL_HANGING_SIGN = game("crimson_wall_hanging_sign");
    public static final Block CRIMSON_WALL_SIGN = game("crimson_wall_sign");
    public static final Block CRYING_OBSIDIAN = game("crying_obsidian");
    public static final net.minecraft.world.level.block.WeatheringCopperCollection<net.minecraft.world.level.block.Block> CUT_COPPER = kiln.Constants.copperBlocks("cut_copper");
    public static final net.minecraft.world.level.block.WeatheringCopperCollection<net.minecraft.world.level.block.Block> CUT_COPPER_SLAB = kiln.Constants.copperBlocks("cut_copper_slab");
    public static final net.minecraft.world.level.block.WeatheringCopperCollection<net.minecraft.world.level.block.Block> CUT_COPPER_STAIRS = kiln.Constants.copperBlocks("cut_copper_stairs");
    public static final Block CUT_RED_SANDSTONE = game("cut_red_sandstone");
    public static final Block CUT_RED_SANDSTONE_SLAB = game("cut_red_sandstone_slab");
    public static final Block CUT_SANDSTONE = game("cut_sandstone");
    public static final Block CUT_SANDSTONE_SLAB = game("cut_sandstone_slab");
    public static final Block CYAN_BANNER = game("cyan_banner");
    public static final Block CYAN_BED = game("cyan_bed");
    public static final Block CYAN_CANDLE = game("cyan_candle");
    public static final Block CYAN_CANDLE_CAKE = game("cyan_candle_cake");
    public static final Block CYAN_CARPET = game("cyan_carpet");
    public static final Block CYAN_CONCRETE = game("cyan_concrete");
    public static final Block CYAN_CONCRETE_POWDER = game("cyan_concrete_powder");
    public static final Block CYAN_CONCRETE_SLAB = game("cyan_concrete_slab");
    public static final Block CYAN_CONCRETE_STAIRS = game("cyan_concrete_stairs");
    public static final Block CYAN_GLAZED_TERRACOTTA = game("cyan_glazed_terracotta");
    public static final Block CYAN_SHULKER_BOX = game("cyan_shulker_box");
    public static final Block CYAN_STAINED_GLASS = game("cyan_stained_glass");
    public static final Block CYAN_STAINED_GLASS_PANE = game("cyan_stained_glass_pane");
    public static final Block CYAN_TERRACOTTA = game("cyan_terracotta");
    public static final Block CYAN_WALL_BANNER = game("cyan_wall_banner");
    public static final Block CYAN_WOOL = game("cyan_wool");
    public static final Block CYAN_WOOL_SLAB = game("cyan_wool_slab");
    public static final Block CYAN_WOOL_STAIRS = game("cyan_wool_stairs");
    public static final Block DANDELION = game("dandelion");
    public static final Block DARK_OAK_BUTTON = game("dark_oak_button");
    public static final Block DARK_OAK_DOOR = game("dark_oak_door");
    public static final Block DARK_OAK_FENCE = game("dark_oak_fence");
    public static final Block DARK_OAK_FENCE_GATE = game("dark_oak_fence_gate");
    public static final Block DARK_OAK_HANGING_SIGN = game("dark_oak_hanging_sign");
    public static final Block DARK_OAK_LEAVES = game("dark_oak_leaves");
    public static final Block DARK_OAK_LOG = game("dark_oak_log");
    public static final Block DARK_OAK_PLANKS = game("dark_oak_planks");
    public static final Block DARK_OAK_PRESSURE_PLATE = game("dark_oak_pressure_plate");
    public static final Block DARK_OAK_SAPLING = game("dark_oak_sapling");
    public static final Block DARK_OAK_SHELF = game("dark_oak_shelf");
    public static final Block DARK_OAK_SIGN = game("dark_oak_sign");
    public static final Block DARK_OAK_SLAB = game("dark_oak_slab");
    public static final Block DARK_OAK_STAIRS = game("dark_oak_stairs");
    public static final Block DARK_OAK_TRAPDOOR = game("dark_oak_trapdoor");
    public static final Block DARK_OAK_WALL_HANGING_SIGN = game("dark_oak_wall_hanging_sign");
    public static final Block DARK_OAK_WALL_SIGN = game("dark_oak_wall_sign");
    public static final Block DARK_OAK_WOOD = game("dark_oak_wood");
    public static final Block DARK_PRISMARINE = game("dark_prismarine");
    public static final Block DARK_PRISMARINE_SLAB = game("dark_prismarine_slab");
    public static final Block DARK_PRISMARINE_STAIRS = game("dark_prismarine_stairs");
    public static final Block DAYLIGHT_DETECTOR = game("daylight_detector");
    public static final Block DEAD_BRAIN_CORAL = game("dead_brain_coral");
    public static final Block DEAD_BRAIN_CORAL_BLOCK = game("dead_brain_coral_block");
    public static final Block DEAD_BRAIN_CORAL_FAN = game("dead_brain_coral_fan");
    public static final Block DEAD_BRAIN_CORAL_WALL_FAN = game("dead_brain_coral_wall_fan");
    public static final Block DEAD_BUBBLE_CORAL = game("dead_bubble_coral");
    public static final Block DEAD_BUBBLE_CORAL_BLOCK = game("dead_bubble_coral_block");
    public static final Block DEAD_BUBBLE_CORAL_FAN = game("dead_bubble_coral_fan");
    public static final Block DEAD_BUBBLE_CORAL_WALL_FAN = game("dead_bubble_coral_wall_fan");
    public static final Block DEAD_BUSH = game("dead_bush");
    public static final Block DEAD_FIRE_CORAL = game("dead_fire_coral");
    public static final Block DEAD_FIRE_CORAL_BLOCK = game("dead_fire_coral_block");
    public static final Block DEAD_FIRE_CORAL_FAN = game("dead_fire_coral_fan");
    public static final Block DEAD_FIRE_CORAL_WALL_FAN = game("dead_fire_coral_wall_fan");
    public static final Block DEAD_HORN_CORAL = game("dead_horn_coral");
    public static final Block DEAD_HORN_CORAL_BLOCK = game("dead_horn_coral_block");
    public static final Block DEAD_HORN_CORAL_FAN = game("dead_horn_coral_fan");
    public static final Block DEAD_HORN_CORAL_WALL_FAN = game("dead_horn_coral_wall_fan");
    public static final Block DEAD_TUBE_CORAL = game("dead_tube_coral");
    public static final Block DEAD_TUBE_CORAL_BLOCK = game("dead_tube_coral_block");
    public static final Block DEAD_TUBE_CORAL_FAN = game("dead_tube_coral_fan");
    public static final Block DEAD_TUBE_CORAL_WALL_FAN = game("dead_tube_coral_wall_fan");
    public static final Block DECORATED_POT = game("decorated_pot");
    public static final Block DEEPSLATE = game("deepslate");
    public static final Block DEEPSLATE_BRICK_SLAB = game("deepslate_brick_slab");
    public static final Block DEEPSLATE_BRICK_STAIRS = game("deepslate_brick_stairs");
    public static final Block DEEPSLATE_BRICK_WALL = game("deepslate_brick_wall");
    public static final Block DEEPSLATE_BRICKS = game("deepslate_bricks");
    public static final Block DEEPSLATE_COAL_ORE = game("deepslate_coal_ore");
    public static final Block DEEPSLATE_COPPER_ORE = game("deepslate_copper_ore");
    public static final Block DEEPSLATE_DIAMOND_ORE = game("deepslate_diamond_ore");
    public static final Block DEEPSLATE_EMERALD_ORE = game("deepslate_emerald_ore");
    public static final Block DEEPSLATE_GOLD_ORE = game("deepslate_gold_ore");
    public static final Block DEEPSLATE_IRON_ORE = game("deepslate_iron_ore");
    public static final Block DEEPSLATE_LAPIS_ORE = game("deepslate_lapis_ore");
    public static final Block DEEPSLATE_REDSTONE_ORE = game("deepslate_redstone_ore");
    public static final Block DEEPSLATE_TILE_SLAB = game("deepslate_tile_slab");
    public static final Block DEEPSLATE_TILE_STAIRS = game("deepslate_tile_stairs");
    public static final Block DEEPSLATE_TILE_WALL = game("deepslate_tile_wall");
    public static final Block DEEPSLATE_TILES = game("deepslate_tiles");
    public static final Block DETECTOR_RAIL = game("detector_rail");
    public static final Block DIAMOND_BLOCK = game("diamond_block");
    public static final Block DIAMOND_ORE = game("diamond_ore");
    public static final Block DIORITE = game("diorite");
    public static final Block DIORITE_SLAB = game("diorite_slab");
    public static final Block DIORITE_STAIRS = game("diorite_stairs");
    public static final Block DIORITE_WALL = game("diorite_wall");
    public static final Block DIRT_PATH = game("dirt_path");
    public static final Block DISPENSER = game("dispenser");
    public static final Block DRAGON_HEAD = game("dragon_head");
    public static final Block DRAGON_WALL_HEAD = game("dragon_wall_head");
    public static final Block DRIED_GHAST = game("dried_ghast");
    public static final Block DRIED_KELP_BLOCK = game("dried_kelp_block");
    public static final Block DRIPSTONE_BLOCK = game("dripstone_block");
    public static final Block DROPPER = game("dropper");
    public static final Block EMERALD_BLOCK = game("emerald_block");
    public static final Block EMERALD_ORE = game("emerald_ore");
    public static final Block ENCHANTING_TABLE = game("enchanting_table");
    public static final Block END_GATEWAY = game("end_gateway");
    public static final Block END_PORTAL = game("end_portal");
    public static final Block END_PORTAL_FRAME = game("end_portal_frame");
    public static final Block END_ROD = game("end_rod");
    public static final Block END_STONE_BRICK_SLAB = game("end_stone_brick_slab");
    public static final Block END_STONE_BRICK_STAIRS = game("end_stone_brick_stairs");
    public static final Block END_STONE_BRICK_WALL = game("end_stone_brick_wall");
    public static final Block END_STONE_BRICKS = game("end_stone_bricks");
    public static final Block ENDER_CHEST = game("ender_chest");
    public static final Block EXPOSED_CHISELED_COPPER = game("exposed_chiseled_copper");
    public static final Block EXPOSED_COPPER = game("exposed_copper");
    public static final Block EXPOSED_COPPER_BARS = game("exposed_copper_bars");
    public static final Block EXPOSED_COPPER_BULB = game("exposed_copper_bulb");
    public static final Block EXPOSED_COPPER_CHAIN = game("exposed_copper_chain");
    public static final Block EXPOSED_COPPER_CHEST = game("exposed_copper_chest");
    public static final Block EXPOSED_COPPER_DOOR = game("exposed_copper_door");
    public static final Block EXPOSED_COPPER_GOLEM_STATUE = game("exposed_copper_golem_statue");
    public static final Block EXPOSED_COPPER_GRATE = game("exposed_copper_grate");
    public static final Block EXPOSED_COPPER_LANTERN = game("exposed_copper_lantern");
    public static final Block EXPOSED_COPPER_TRAPDOOR = game("exposed_copper_trapdoor");
    public static final Block EXPOSED_CUT_COPPER = game("exposed_cut_copper");
    public static final Block EXPOSED_CUT_COPPER_SLAB = game("exposed_cut_copper_slab");
    public static final Block EXPOSED_CUT_COPPER_STAIRS = game("exposed_cut_copper_stairs");
    public static final Block EXPOSED_LIGHTNING_ROD = game("exposed_lightning_rod");
    public static final Block FERN = game("fern");
    public static final Block FIRE = register("fire", FireBlock::new); // its own class: GlitchCore casts it (D-314)
    public static final Block FIRE_CORAL = game("fire_coral");
    public static final Block FIRE_CORAL_BLOCK = game("fire_coral_block");
    public static final Block FIRE_CORAL_FAN = game("fire_coral_fan");
    public static final Block FIRE_CORAL_WALL_FAN = game("fire_coral_wall_fan");
    public static final Block FIREFLY_BUSH = game("firefly_bush");
    public static final Block FLOWER_POT = game("flower_pot");
    public static final Block FLOWERING_AZALEA = game("flowering_azalea");
    public static final Block FLOWERING_AZALEA_LEAVES = game("flowering_azalea_leaves");
    public static final Block FROGSPAWN = game("frogspawn");
    public static final Block GILDED_BLACKSTONE = game("gilded_blackstone");
    public static final Block GLASS_PANE = game("glass_pane");
    public static final Block GLOW_LICHEN = game("glow_lichen");
    public static final Block GOLD_BLOCK = game("gold_block");
    public static final Block GOLD_ORE = game("gold_ore");
    public static final Block GOLDEN_DANDELION = game("golden_dandelion");
    public static final Block GRANITE = game("granite");
    public static final Block GRANITE_SLAB = game("granite_slab");
    public static final Block GRANITE_STAIRS = game("granite_stairs");
    public static final Block GRANITE_WALL = game("granite_wall");
    public static final Block GRAVEL = game("gravel");
    public static final Block GRAY_BANNER = game("gray_banner");
    public static final Block GRAY_BED = game("gray_bed");
    public static final Block GRAY_CANDLE = game("gray_candle");
    public static final Block GRAY_CANDLE_CAKE = game("gray_candle_cake");
    public static final Block GRAY_CARPET = game("gray_carpet");
    public static final Block GRAY_CONCRETE = game("gray_concrete");
    public static final Block GRAY_CONCRETE_POWDER = game("gray_concrete_powder");
    public static final Block GRAY_CONCRETE_SLAB = game("gray_concrete_slab");
    public static final Block GRAY_CONCRETE_STAIRS = game("gray_concrete_stairs");
    public static final Block GRAY_GLAZED_TERRACOTTA = game("gray_glazed_terracotta");
    public static final Block GRAY_SHULKER_BOX = game("gray_shulker_box");
    public static final Block GRAY_STAINED_GLASS = game("gray_stained_glass");
    public static final Block GRAY_STAINED_GLASS_PANE = game("gray_stained_glass_pane");
    public static final Block GRAY_TERRACOTTA = game("gray_terracotta");
    public static final Block GRAY_WALL_BANNER = game("gray_wall_banner");
    public static final Block GRAY_WOOL = game("gray_wool");
    public static final Block GRAY_WOOL_SLAB = game("gray_wool_slab");
    public static final Block GRAY_WOOL_STAIRS = game("gray_wool_stairs");
    public static final Block GREEN_BANNER = game("green_banner");
    public static final Block GREEN_BED = game("green_bed");
    public static final Block GREEN_CANDLE = game("green_candle");
    public static final Block GREEN_CANDLE_CAKE = game("green_candle_cake");
    public static final Block GREEN_CARPET = game("green_carpet");
    public static final Block GREEN_CONCRETE = game("green_concrete");
    public static final Block GREEN_CONCRETE_POWDER = game("green_concrete_powder");
    public static final Block GREEN_CONCRETE_SLAB = game("green_concrete_slab");
    public static final Block GREEN_CONCRETE_STAIRS = game("green_concrete_stairs");
    public static final Block GREEN_GLAZED_TERRACOTTA = game("green_glazed_terracotta");
    public static final Block GREEN_SHULKER_BOX = game("green_shulker_box");
    public static final Block GREEN_STAINED_GLASS = game("green_stained_glass");
    public static final Block GREEN_STAINED_GLASS_PANE = game("green_stained_glass_pane");
    public static final Block GREEN_TERRACOTTA = game("green_terracotta");
    public static final Block GREEN_WALL_BANNER = game("green_wall_banner");
    public static final Block GREEN_WOOL = game("green_wool");
    public static final Block GREEN_WOOL_SLAB = game("green_wool_slab");
    public static final Block GREEN_WOOL_STAIRS = game("green_wool_stairs");
    public static final Block HANGING_ROOTS = game("hanging_roots");
    public static final Block HAY_BLOCK = game("hay_block");
    public static final Block HEAVY_CORE = game("heavy_core");
    public static final Block HEAVY_WEIGHTED_PRESSURE_PLATE = game("heavy_weighted_pressure_plate");
    public static final Block HONEY_BLOCK = game("honey_block");
    public static final Block HONEYCOMB_BLOCK = game("honeycomb_block");
    public static final Block HORN_CORAL = game("horn_coral");
    public static final Block HORN_CORAL_BLOCK = game("horn_coral_block");
    public static final Block HORN_CORAL_FAN = game("horn_coral_fan");
    public static final Block HORN_CORAL_WALL_FAN = game("horn_coral_wall_fan");
    public static final Block INFESTED_CHISELED_STONE_BRICKS = game("infested_chiseled_stone_bricks");
    public static final Block INFESTED_COBBLESTONE = game("infested_cobblestone");
    public static final Block INFESTED_CRACKED_STONE_BRICKS = game("infested_cracked_stone_bricks");
    public static final Block INFESTED_DEEPSLATE = game("infested_deepslate");
    public static final Block INFESTED_MOSSY_STONE_BRICKS = game("infested_mossy_stone_bricks");
    public static final Block INFESTED_STONE = game("infested_stone");
    public static final Block INFESTED_STONE_BRICKS = game("infested_stone_bricks");
    public static final Block IRON_BARS = game("iron_bars");
    public static final Block IRON_BLOCK = game("iron_block");
    public static final Block IRON_CHAIN = game("iron_chain");
    public static final Block IRON_ORE = game("iron_ore");
    public static final Block IRON_TRAPDOOR = game("iron_trapdoor");
    public static final Block JACK_O_LANTERN = game("jack_o_lantern");
    public static final Block JIGSAW = game("jigsaw");
    public static final Block JUKEBOX = game("jukebox");
    public static final Block JUNGLE_BUTTON = game("jungle_button");
    public static final Block JUNGLE_DOOR = game("jungle_door");
    public static final Block JUNGLE_FENCE = game("jungle_fence");
    public static final Block JUNGLE_FENCE_GATE = game("jungle_fence_gate");
    public static final Block JUNGLE_HANGING_SIGN = game("jungle_hanging_sign");
    public static final Block JUNGLE_LEAVES = game("jungle_leaves");
    public static final Block JUNGLE_LOG = game("jungle_log");
    public static final Block JUNGLE_PLANKS = game("jungle_planks");
    public static final Block JUNGLE_PRESSURE_PLATE = game("jungle_pressure_plate");
    public static final Block JUNGLE_SAPLING = game("jungle_sapling");
    public static final Block JUNGLE_SHELF = game("jungle_shelf");
    public static final Block JUNGLE_SIGN = game("jungle_sign");
    public static final Block JUNGLE_SLAB = game("jungle_slab");
    public static final Block JUNGLE_STAIRS = game("jungle_stairs");
    public static final Block JUNGLE_TRAPDOOR = game("jungle_trapdoor");
    public static final Block JUNGLE_WALL_HANGING_SIGN = game("jungle_wall_hanging_sign");
    public static final Block JUNGLE_WALL_SIGN = game("jungle_wall_sign");
    public static final Block JUNGLE_WOOD = game("jungle_wood");
    public static final Block LADDER = game("ladder");
    public static final Block LANTERN = game("lantern");
    public static final Block LAPIS_BLOCK = game("lapis_block");
    public static final Block LAPIS_ORE = game("lapis_ore");
    public static final Block LARGE_AMETHYST_BUD = game("large_amethyst_bud");
    public static final Block LARGE_FERN = game("large_fern");
    public static final Block LEAF_LITTER = game("leaf_litter");
    public static final Block LECTERN = game("lectern");
    public static final Block LEVER = game("lever");
    public static final Block LIGHT = game("light");
    public static final Block LIGHT_BLUE_BANNER = game("light_blue_banner");
    public static final Block LIGHT_BLUE_BED = game("light_blue_bed");
    public static final Block LIGHT_BLUE_CANDLE = game("light_blue_candle");
    public static final Block LIGHT_BLUE_CANDLE_CAKE = game("light_blue_candle_cake");
    public static final Block LIGHT_BLUE_CARPET = game("light_blue_carpet");
    public static final Block LIGHT_BLUE_CONCRETE = game("light_blue_concrete");
    public static final Block LIGHT_BLUE_CONCRETE_POWDER = game("light_blue_concrete_powder");
    public static final Block LIGHT_BLUE_CONCRETE_SLAB = game("light_blue_concrete_slab");
    public static final Block LIGHT_BLUE_CONCRETE_STAIRS = game("light_blue_concrete_stairs");
    public static final Block LIGHT_BLUE_GLAZED_TERRACOTTA = game("light_blue_glazed_terracotta");
    public static final Block LIGHT_BLUE_SHULKER_BOX = game("light_blue_shulker_box");
    public static final Block LIGHT_BLUE_STAINED_GLASS = game("light_blue_stained_glass");
    public static final Block LIGHT_BLUE_STAINED_GLASS_PANE = game("light_blue_stained_glass_pane");
    public static final Block LIGHT_BLUE_TERRACOTTA = game("light_blue_terracotta");
    public static final Block LIGHT_BLUE_WALL_BANNER = game("light_blue_wall_banner");
    public static final Block LIGHT_BLUE_WOOL = game("light_blue_wool");
    public static final Block LIGHT_BLUE_WOOL_SLAB = game("light_blue_wool_slab");
    public static final Block LIGHT_BLUE_WOOL_STAIRS = game("light_blue_wool_stairs");
    public static final Block LIGHT_GRAY_BANNER = game("light_gray_banner");
    public static final Block LIGHT_GRAY_BED = game("light_gray_bed");
    public static final Block LIGHT_GRAY_CANDLE = game("light_gray_candle");
    public static final Block LIGHT_GRAY_CANDLE_CAKE = game("light_gray_candle_cake");
    public static final Block LIGHT_GRAY_CARPET = game("light_gray_carpet");
    public static final Block LIGHT_GRAY_CONCRETE = game("light_gray_concrete");
    public static final Block LIGHT_GRAY_CONCRETE_POWDER = game("light_gray_concrete_powder");
    public static final Block LIGHT_GRAY_CONCRETE_SLAB = game("light_gray_concrete_slab");
    public static final Block LIGHT_GRAY_CONCRETE_STAIRS = game("light_gray_concrete_stairs");
    public static final Block LIGHT_GRAY_GLAZED_TERRACOTTA = game("light_gray_glazed_terracotta");
    public static final Block LIGHT_GRAY_SHULKER_BOX = game("light_gray_shulker_box");
    public static final Block LIGHT_GRAY_STAINED_GLASS = game("light_gray_stained_glass");
    public static final Block LIGHT_GRAY_STAINED_GLASS_PANE = game("light_gray_stained_glass_pane");
    public static final Block LIGHT_GRAY_TERRACOTTA = game("light_gray_terracotta");
    public static final Block LIGHT_GRAY_WALL_BANNER = game("light_gray_wall_banner");
    public static final Block LIGHT_GRAY_WOOL = game("light_gray_wool");
    public static final Block LIGHT_GRAY_WOOL_SLAB = game("light_gray_wool_slab");
    public static final Block LIGHT_GRAY_WOOL_STAIRS = game("light_gray_wool_stairs");
    public static final Block LIGHT_WEIGHTED_PRESSURE_PLATE = game("light_weighted_pressure_plate");
    public static final net.minecraft.world.level.block.WeatheringCopperCollection<net.minecraft.world.level.block.Block> LIGHTNING_ROD = kiln.Constants.copperBlocks("lightning_rod");
    public static final Block LILAC = game("lilac");
    public static final Block LILY_OF_THE_VALLEY = game("lily_of_the_valley");
    public static final Block LILY_PAD = game("lily_pad");
    public static final Block LIME_BANNER = game("lime_banner");
    public static final Block LIME_BED = game("lime_bed");
    public static final Block LIME_CANDLE = game("lime_candle");
    public static final Block LIME_CANDLE_CAKE = game("lime_candle_cake");
    public static final Block LIME_CARPET = game("lime_carpet");
    public static final Block LIME_CONCRETE = game("lime_concrete");
    public static final Block LIME_CONCRETE_POWDER = game("lime_concrete_powder");
    public static final Block LIME_CONCRETE_SLAB = game("lime_concrete_slab");
    public static final Block LIME_CONCRETE_STAIRS = game("lime_concrete_stairs");
    public static final Block LIME_GLAZED_TERRACOTTA = game("lime_glazed_terracotta");
    public static final Block LIME_SHULKER_BOX = game("lime_shulker_box");
    public static final Block LIME_STAINED_GLASS = game("lime_stained_glass");
    public static final Block LIME_STAINED_GLASS_PANE = game("lime_stained_glass_pane");
    public static final Block LIME_TERRACOTTA = game("lime_terracotta");
    public static final Block LIME_WALL_BANNER = game("lime_wall_banner");
    public static final Block LIME_WOOL = game("lime_wool");
    public static final Block LIME_WOOL_SLAB = game("lime_wool_slab");
    public static final Block LIME_WOOL_STAIRS = game("lime_wool_stairs");
    public static final Block LODESTONE = game("lodestone");
    public static final Block LOOM = game("loom");
    public static final Block MAGENTA_BANNER = game("magenta_banner");
    public static final Block MAGENTA_BED = game("magenta_bed");
    public static final Block MAGENTA_CANDLE = game("magenta_candle");
    public static final Block MAGENTA_CANDLE_CAKE = game("magenta_candle_cake");
    public static final Block MAGENTA_CARPET = game("magenta_carpet");
    public static final Block MAGENTA_CONCRETE = game("magenta_concrete");
    public static final Block MAGENTA_CONCRETE_POWDER = game("magenta_concrete_powder");
    public static final Block MAGENTA_CONCRETE_SLAB = game("magenta_concrete_slab");
    public static final Block MAGENTA_CONCRETE_STAIRS = game("magenta_concrete_stairs");
    public static final Block MAGENTA_GLAZED_TERRACOTTA = game("magenta_glazed_terracotta");
    public static final Block MAGENTA_SHULKER_BOX = game("magenta_shulker_box");
    public static final Block MAGENTA_STAINED_GLASS = game("magenta_stained_glass");
    public static final Block MAGENTA_STAINED_GLASS_PANE = game("magenta_stained_glass_pane");
    public static final Block MAGENTA_TERRACOTTA = game("magenta_terracotta");
    public static final Block MAGENTA_WALL_BANNER = game("magenta_wall_banner");
    public static final Block MAGENTA_WOOL = game("magenta_wool");
    public static final Block MAGENTA_WOOL_SLAB = game("magenta_wool_slab");
    public static final Block MAGENTA_WOOL_STAIRS = game("magenta_wool_stairs");
    public static final Block MAGMA_BLOCK = game("magma_block");
    public static final Block MANGROVE_BUTTON = game("mangrove_button");
    public static final Block MANGROVE_DOOR = game("mangrove_door");
    public static final Block MANGROVE_FENCE = game("mangrove_fence");
    public static final Block MANGROVE_FENCE_GATE = game("mangrove_fence_gate");
    public static final Block MANGROVE_HANGING_SIGN = game("mangrove_hanging_sign");
    public static final Block MANGROVE_LEAVES = game("mangrove_leaves");
    public static final Block MANGROVE_LOG = game("mangrove_log");
    public static final Block MANGROVE_PLANKS = game("mangrove_planks");
    public static final Block MANGROVE_PRESSURE_PLATE = game("mangrove_pressure_plate");
    public static final Block MANGROVE_PROPAGULE = game("mangrove_propagule");
    public static final Block MANGROVE_ROOTS = game("mangrove_roots");
    public static final Block MANGROVE_SHELF = game("mangrove_shelf");
    public static final Block MANGROVE_SIGN = game("mangrove_sign");
    public static final Block MANGROVE_SLAB = game("mangrove_slab");
    public static final Block MANGROVE_STAIRS = game("mangrove_stairs");
    public static final Block MANGROVE_TRAPDOOR = game("mangrove_trapdoor");
    public static final Block MANGROVE_WALL_HANGING_SIGN = game("mangrove_wall_hanging_sign");
    public static final Block MANGROVE_WALL_SIGN = game("mangrove_wall_sign");
    public static final Block MANGROVE_WOOD = game("mangrove_wood");
    public static final Block MEDIUM_AMETHYST_BUD = game("medium_amethyst_bud");
    public static final Block MOSS_BLOCK = game("moss_block");
    public static final Block MOSS_CARPET = game("moss_carpet");
    public static final Block MOSSY_COBBLESTONE = game("mossy_cobblestone");
    public static final Block MOSSY_COBBLESTONE_SLAB = game("mossy_cobblestone_slab");
    public static final Block MOSSY_COBBLESTONE_STAIRS = game("mossy_cobblestone_stairs");
    public static final Block MOSSY_COBBLESTONE_WALL = game("mossy_cobblestone_wall");
    public static final Block MOSSY_STONE_BRICK_SLAB = game("mossy_stone_brick_slab");
    public static final Block MOSSY_STONE_BRICK_STAIRS = game("mossy_stone_brick_stairs");
    public static final Block MOSSY_STONE_BRICK_WALL = game("mossy_stone_brick_wall");
    public static final Block MOSSY_STONE_BRICKS = game("mossy_stone_bricks");
    public static final Block MOVING_PISTON = game("moving_piston");
    public static final Block MUD = game("mud");
    public static final Block MUD_BRICK_SLAB = game("mud_brick_slab");
    public static final Block MUD_BRICK_STAIRS = game("mud_brick_stairs");
    public static final Block MUD_BRICK_WALL = game("mud_brick_wall");
    public static final Block MUD_BRICKS = game("mud_bricks");
    public static final Block MUDDY_MANGROVE_ROOTS = game("muddy_mangrove_roots");
    public static final Block MUSHROOM_STEM = game("mushroom_stem");
    public static final Block MYCELIUM = game("mycelium");
    public static final Block NETHER_BRICK_FENCE = game("nether_brick_fence");
    public static final Block NETHER_BRICK_SLAB = game("nether_brick_slab");
    public static final Block NETHER_BRICK_STAIRS = game("nether_brick_stairs");
    public static final Block NETHER_BRICK_WALL = game("nether_brick_wall");
    public static final Block NETHER_BRICKS = game("nether_bricks");
    public static final Block NETHER_GOLD_ORE = game("nether_gold_ore");
    public static final Block NETHER_PORTAL = game("nether_portal");
    public static final Block NETHER_QUARTZ_ORE = game("nether_quartz_ore");
    public static final Block NETHER_SPROUTS = game("nether_sprouts");
    public static final Block NETHER_WART_BLOCK = game("nether_wart_block");
    public static final Block NETHERITE_BLOCK = game("netherite_block");
    public static final Block NETHERRACK = game("netherrack");
    public static final Block NOTE_BLOCK = game("note_block");
    public static final Block OAK_BUTTON = game("oak_button");
    public static final Block OAK_FENCE = game("oak_fence");
    public static final Block OAK_FENCE_GATE = game("oak_fence_gate");
    public static final Block OAK_HANGING_SIGN = game("oak_hanging_sign");
    public static final Block OAK_LEAVES = game("oak_leaves");
    public static final Block OAK_LOG = game("oak_log");
    public static final Block OAK_PRESSURE_PLATE = game("oak_pressure_plate");
    public static final Block OAK_SAPLING = game("oak_sapling");
    public static final Block OAK_SHELF = game("oak_shelf");
    public static final Block OAK_SIGN = game("oak_sign");
    public static final Block OAK_SLAB = game("oak_slab");
    public static final Block OAK_STAIRS = game("oak_stairs");
    public static final Block OAK_TRAPDOOR = game("oak_trapdoor");
    public static final Block OAK_WALL_HANGING_SIGN = game("oak_wall_hanging_sign");
    public static final Block OAK_WALL_SIGN = game("oak_wall_sign");
    public static final Block OAK_WOOD = game("oak_wood");
    public static final Block OBSERVER = game("observer");
    public static final Block OBSIDIAN = game("obsidian");
    public static final Block OCHRE_FROGLIGHT = game("ochre_froglight");
    public static final Block OPEN_EYEBLOSSOM = game("open_eyeblossom");
    public static final Block ORANGE_BANNER = game("orange_banner");
    public static final Block ORANGE_BED = game("orange_bed");
    public static final Block ORANGE_CANDLE = game("orange_candle");
    public static final Block ORANGE_CANDLE_CAKE = game("orange_candle_cake");
    public static final Block ORANGE_CARPET = game("orange_carpet");
    public static final Block ORANGE_CONCRETE = game("orange_concrete");
    public static final Block ORANGE_CONCRETE_POWDER = game("orange_concrete_powder");
    public static final Block ORANGE_CONCRETE_SLAB = game("orange_concrete_slab");
    public static final Block ORANGE_CONCRETE_STAIRS = game("orange_concrete_stairs");
    public static final Block ORANGE_GLAZED_TERRACOTTA = game("orange_glazed_terracotta");
    public static final Block ORANGE_POPLAR_LEAVES = game("orange_poplar_leaves");
    public static final Block ORANGE_SHULKER_BOX = game("orange_shulker_box");
    public static final Block ORANGE_STAINED_GLASS = game("orange_stained_glass");
    public static final Block ORANGE_STAINED_GLASS_PANE = game("orange_stained_glass_pane");
    public static final Block ORANGE_TERRACOTTA = game("orange_terracotta");
    public static final Block ORANGE_TULIP = game("orange_tulip");
    public static final Block ORANGE_WALL_BANNER = game("orange_wall_banner");
    public static final Block ORANGE_WOOL = game("orange_wool");
    public static final Block ORANGE_WOOL_SLAB = game("orange_wool_slab");
    public static final Block ORANGE_WOOL_STAIRS = game("orange_wool_stairs");
    public static final Block OXEYE_DAISY = game("oxeye_daisy");
    public static final Block OXIDIZED_CHISELED_COPPER = game("oxidized_chiseled_copper");
    public static final Block OXIDIZED_COPPER = game("oxidized_copper");
    public static final Block OXIDIZED_COPPER_BARS = game("oxidized_copper_bars");
    public static final Block OXIDIZED_COPPER_BULB = game("oxidized_copper_bulb");
    public static final Block OXIDIZED_COPPER_CHAIN = game("oxidized_copper_chain");
    public static final Block OXIDIZED_COPPER_CHEST = game("oxidized_copper_chest");
    public static final Block OXIDIZED_COPPER_DOOR = game("oxidized_copper_door");
    public static final Block OXIDIZED_COPPER_GOLEM_STATUE = game("oxidized_copper_golem_statue");
    public static final Block OXIDIZED_COPPER_GRATE = game("oxidized_copper_grate");
    public static final Block OXIDIZED_COPPER_LANTERN = game("oxidized_copper_lantern");
    public static final Block OXIDIZED_COPPER_TRAPDOOR = game("oxidized_copper_trapdoor");
    public static final Block OXIDIZED_CUT_COPPER = game("oxidized_cut_copper");
    public static final Block OXIDIZED_CUT_COPPER_SLAB = game("oxidized_cut_copper_slab");
    public static final Block OXIDIZED_CUT_COPPER_STAIRS = game("oxidized_cut_copper_stairs");
    public static final Block OXIDIZED_LIGHTNING_ROD = game("oxidized_lightning_rod");
    public static final Block PACKED_MUD = game("packed_mud");
    public static final Block PALE_HANGING_MOSS = game("pale_hanging_moss");
    public static final Block PALE_MOSS_BLOCK = game("pale_moss_block");
    public static final Block PALE_MOSS_CARPET = game("pale_moss_carpet");
    public static final Block PALE_OAK_BUTTON = game("pale_oak_button");
    public static final Block PALE_OAK_DOOR = game("pale_oak_door");
    public static final Block PALE_OAK_FENCE = game("pale_oak_fence");
    public static final Block PALE_OAK_FENCE_GATE = game("pale_oak_fence_gate");
    public static final Block PALE_OAK_HANGING_SIGN = game("pale_oak_hanging_sign");
    public static final Block PALE_OAK_LEAVES = game("pale_oak_leaves");
    public static final Block PALE_OAK_LOG = game("pale_oak_log");
    public static final Block PALE_OAK_PLANKS = game("pale_oak_planks");
    public static final Block PALE_OAK_PRESSURE_PLATE = game("pale_oak_pressure_plate");
    public static final Block PALE_OAK_SAPLING = game("pale_oak_sapling");
    public static final Block PALE_OAK_SHELF = game("pale_oak_shelf");
    public static final Block PALE_OAK_SIGN = game("pale_oak_sign");
    public static final Block PALE_OAK_SLAB = game("pale_oak_slab");
    public static final Block PALE_OAK_STAIRS = game("pale_oak_stairs");
    public static final Block PALE_OAK_TRAPDOOR = game("pale_oak_trapdoor");
    public static final Block PALE_OAK_WALL_HANGING_SIGN = game("pale_oak_wall_hanging_sign");
    public static final Block PALE_OAK_WALL_SIGN = game("pale_oak_wall_sign");
    public static final Block PALE_OAK_WOOD = game("pale_oak_wood");
    public static final Block PEARLESCENT_FROGLIGHT = game("pearlescent_froglight");
    public static final Block PEONY = game("peony");
    public static final Block PETRIFIED_OAK_SLAB = game("petrified_oak_slab");
    public static final Block PIGLIN_HEAD = game("piglin_head");
    public static final Block PIGLIN_WALL_HEAD = game("piglin_wall_head");
    public static final Block PINK_BANNER = game("pink_banner");
    public static final Block PINK_BED = game("pink_bed");
    public static final Block PINK_CANDLE = game("pink_candle");
    public static final Block PINK_CANDLE_CAKE = game("pink_candle_cake");
    public static final Block PINK_CARPET = game("pink_carpet");
    public static final Block PINK_CONCRETE = game("pink_concrete");
    public static final Block PINK_CONCRETE_POWDER = game("pink_concrete_powder");
    public static final Block PINK_CONCRETE_SLAB = game("pink_concrete_slab");
    public static final Block PINK_CONCRETE_STAIRS = game("pink_concrete_stairs");
    public static final Block PINK_GLAZED_TERRACOTTA = game("pink_glazed_terracotta");
    public static final Block PINK_PETALS = game("pink_petals");
    public static final Block PINK_SHULKER_BOX = game("pink_shulker_box");
    public static final Block PINK_STAINED_GLASS = game("pink_stained_glass");
    public static final Block PINK_STAINED_GLASS_PANE = game("pink_stained_glass_pane");
    public static final Block PINK_TERRACOTTA = game("pink_terracotta");
    public static final Block PINK_TULIP = game("pink_tulip");
    public static final Block PINK_WALL_BANNER = game("pink_wall_banner");
    public static final Block PINK_WOOL = game("pink_wool");
    public static final Block PINK_WOOL_SLAB = game("pink_wool_slab");
    public static final Block PINK_WOOL_STAIRS = game("pink_wool_stairs");
    public static final Block PISTON = game("piston");
    public static final Block PISTON_HEAD = game("piston_head");
    public static final Block PITCHER_PLANT = game("pitcher_plant");
    public static final Block PLAYER_HEAD = game("player_head");
    public static final Block PLAYER_WALL_HEAD = game("player_wall_head");
    public static final Block PODZOL = game("podzol");
    public static final Block POINTED_DRIPSTONE = game("pointed_dripstone");
    public static final Block POLISHED_ANDESITE = game("polished_andesite");
    public static final Block POLISHED_ANDESITE_SLAB = game("polished_andesite_slab");
    public static final Block POLISHED_ANDESITE_STAIRS = game("polished_andesite_stairs");
    public static final Block POLISHED_BASALT = game("polished_basalt");
    public static final Block POLISHED_BLACKSTONE = game("polished_blackstone");
    public static final Block POLISHED_BLACKSTONE_BRICK_SLAB = game("polished_blackstone_brick_slab");
    public static final Block POLISHED_BLACKSTONE_BRICK_STAIRS = game("polished_blackstone_brick_stairs");
    public static final Block POLISHED_BLACKSTONE_BRICK_WALL = game("polished_blackstone_brick_wall");
    public static final Block POLISHED_BLACKSTONE_BRICKS = game("polished_blackstone_bricks");
    public static final Block POLISHED_BLACKSTONE_BUTTON = game("polished_blackstone_button");
    public static final Block POLISHED_BLACKSTONE_PRESSURE_PLATE = game("polished_blackstone_pressure_plate");
    public static final Block POLISHED_BLACKSTONE_SLAB = game("polished_blackstone_slab");
    public static final Block POLISHED_BLACKSTONE_STAIRS = game("polished_blackstone_stairs");
    public static final Block POLISHED_BLACKSTONE_WALL = game("polished_blackstone_wall");
    public static final Block POLISHED_CINNABAR = game("polished_cinnabar");
    public static final Block POLISHED_CINNABAR_SLAB = game("polished_cinnabar_slab");
    public static final Block POLISHED_CINNABAR_STAIRS = game("polished_cinnabar_stairs");
    public static final Block POLISHED_CINNABAR_WALL = game("polished_cinnabar_wall");
    public static final Block POLISHED_DEEPSLATE = game("polished_deepslate");
    public static final Block POLISHED_DEEPSLATE_SLAB = game("polished_deepslate_slab");
    public static final Block POLISHED_DEEPSLATE_STAIRS = game("polished_deepslate_stairs");
    public static final Block POLISHED_DEEPSLATE_WALL = game("polished_deepslate_wall");
    public static final Block POLISHED_DIORITE = game("polished_diorite");
    public static final Block POLISHED_DIORITE_SLAB = game("polished_diorite_slab");
    public static final Block POLISHED_DIORITE_STAIRS = game("polished_diorite_stairs");
    public static final Block POLISHED_GRANITE = game("polished_granite");
    public static final Block POLISHED_GRANITE_SLAB = game("polished_granite_slab");
    public static final Block POLISHED_GRANITE_STAIRS = game("polished_granite_stairs");
    public static final Block POLISHED_SULFUR = game("polished_sulfur");
    public static final Block POLISHED_SULFUR_SLAB = game("polished_sulfur_slab");
    public static final Block POLISHED_SULFUR_STAIRS = game("polished_sulfur_stairs");
    public static final Block POLISHED_SULFUR_WALL = game("polished_sulfur_wall");
    public static final Block POLISHED_TUFF = game("polished_tuff");
    public static final Block POLISHED_TUFF_SLAB = game("polished_tuff_slab");
    public static final Block POLISHED_TUFF_STAIRS = game("polished_tuff_stairs");
    public static final Block POLISHED_TUFF_WALL = game("polished_tuff_wall");
    public static final Block POPLAR_BUTTON = game("poplar_button");
    public static final Block POPLAR_DOOR = game("poplar_door");
    public static final Block POPLAR_FENCE = game("poplar_fence");
    public static final Block POPLAR_FENCE_GATE = game("poplar_fence_gate");
    public static final Block POPLAR_HANGING_SIGN = game("poplar_hanging_sign");
    public static final Block POPLAR_LOG = game("poplar_log");
    public static final Block POPLAR_PLANKS = game("poplar_planks");
    public static final Block POPLAR_PRESSURE_PLATE = game("poplar_pressure_plate");
    public static final Block POPLAR_SAPLING = game("poplar_sapling");
    public static final Block POPLAR_SHELF = game("poplar_shelf");
    public static final Block POPLAR_SIGN = game("poplar_sign");
    public static final Block POPLAR_SLAB = game("poplar_slab");
    public static final Block POPLAR_STAIRS = game("poplar_stairs");
    public static final Block POPLAR_TRAPDOOR = game("poplar_trapdoor");
    public static final Block POPLAR_WALL_HANGING_SIGN = game("poplar_wall_hanging_sign");
    public static final Block POPLAR_WALL_SIGN = game("poplar_wall_sign");
    public static final Block POPLAR_WOOD = game("poplar_wood");
    public static final Block POPPY = game("poppy");
    public static final Block POTENT_SULFUR = game("potent_sulfur");
    public static final Block POTTED_ACACIA_SAPLING = game("potted_acacia_sapling");
    public static final Block POTTED_ALLIUM = game("potted_allium");
    public static final Block POTTED_AZALEA_BUSH = game("potted_azalea_bush");
    public static final Block POTTED_AZURE_BLUET = game("potted_azure_bluet");
    public static final Block POTTED_BAMBOO = game("potted_bamboo");
    public static final Block POTTED_BIRCH_SAPLING = game("potted_birch_sapling");
    public static final Block POTTED_BLUE_ORCHID = game("potted_blue_orchid");
    public static final Block POTTED_BROWN_MUSHROOM = game("potted_brown_mushroom");
    public static final Block POTTED_CACTUS = game("potted_cactus");
    public static final Block POTTED_CHERRY_SAPLING = game("potted_cherry_sapling");
    public static final Block POTTED_CLOSED_EYEBLOSSOM = game("potted_closed_eyeblossom");
    public static final Block POTTED_CORNFLOWER = game("potted_cornflower");
    public static final Block POTTED_CRIMSON_FUNGUS = game("potted_crimson_fungus");
    public static final Block POTTED_CRIMSON_ROOTS = game("potted_crimson_roots");
    public static final Block POTTED_DANDELION = game("potted_dandelion");
    public static final Block POTTED_DARK_OAK_SAPLING = game("potted_dark_oak_sapling");
    public static final Block POTTED_DEAD_BUSH = game("potted_dead_bush");
    public static final Block POTTED_FERN = game("potted_fern");
    public static final Block POTTED_FLOWERING_AZALEA_BUSH = game("potted_flowering_azalea_bush");
    public static final Block POTTED_GOLDEN_DANDELION = game("potted_golden_dandelion");
    public static final Block POTTED_JUNGLE_SAPLING = game("potted_jungle_sapling");
    public static final Block POTTED_LILY_OF_THE_VALLEY = game("potted_lily_of_the_valley");
    public static final Block POTTED_MANGROVE_PROPAGULE = game("potted_mangrove_propagule");
    public static final Block POTTED_OAK_SAPLING = game("potted_oak_sapling");
    public static final Block POTTED_OPEN_EYEBLOSSOM = game("potted_open_eyeblossom");
    public static final Block POTTED_ORANGE_TULIP = game("potted_orange_tulip");
    public static final Block POTTED_OXEYE_DAISY = game("potted_oxeye_daisy");
    public static final Block POTTED_PALE_OAK_SAPLING = game("potted_pale_oak_sapling");
    public static final Block POTTED_PINK_TULIP = game("potted_pink_tulip");
    public static final Block POTTED_POPLAR_SAPLING = game("potted_poplar_sapling");
    public static final Block POTTED_POPPY = game("potted_poppy");
    public static final Block POTTED_RED_MUSHROOM = game("potted_red_mushroom");
    public static final Block POTTED_RED_TULIP = game("potted_red_tulip");
    public static final Block POTTED_TORCHFLOWER = game("potted_torchflower");
    public static final Block POTTED_WARPED_FUNGUS = game("potted_warped_fungus");
    public static final Block POTTED_WARPED_ROOTS = game("potted_warped_roots");
    public static final Block POTTED_WHITE_TULIP = game("potted_white_tulip");
    public static final Block POTTED_WITHER_ROSE = game("potted_wither_rose");
    public static final Block POWDER_SNOW = game("powder_snow");
    public static final Block POWDER_SNOW_CAULDRON = game("powder_snow_cauldron");
    public static final Block POWERED_RAIL = game("powered_rail");
    public static final Block PRISMARINE = game("prismarine");
    public static final Block PRISMARINE_BRICK_SLAB = game("prismarine_brick_slab");
    public static final Block PRISMARINE_BRICK_STAIRS = game("prismarine_brick_stairs");
    public static final Block PRISMARINE_BRICKS = game("prismarine_bricks");
    public static final Block PRISMARINE_SLAB = game("prismarine_slab");
    public static final Block PRISMARINE_STAIRS = game("prismarine_stairs");
    public static final Block PRISMARINE_WALL = game("prismarine_wall");
    public static final Block PURPLE_BANNER = game("purple_banner");
    public static final Block PURPLE_BED = game("purple_bed");
    public static final Block PURPLE_CANDLE = game("purple_candle");
    public static final Block PURPLE_CANDLE_CAKE = game("purple_candle_cake");
    public static final Block PURPLE_CARPET = game("purple_carpet");
    public static final Block PURPLE_CONCRETE = game("purple_concrete");
    public static final Block PURPLE_CONCRETE_POWDER = game("purple_concrete_powder");
    public static final Block PURPLE_CONCRETE_SLAB = game("purple_concrete_slab");
    public static final Block PURPLE_CONCRETE_STAIRS = game("purple_concrete_stairs");
    public static final Block PURPLE_GLAZED_TERRACOTTA = game("purple_glazed_terracotta");
    public static final Block PURPLE_SHULKER_BOX = game("purple_shulker_box");
    public static final Block PURPLE_STAINED_GLASS = game("purple_stained_glass");
    public static final Block PURPLE_STAINED_GLASS_PANE = game("purple_stained_glass_pane");
    public static final Block PURPLE_TERRACOTTA = game("purple_terracotta");
    public static final Block PURPLE_WALL_BANNER = game("purple_wall_banner");
    public static final Block PURPLE_WOOL = game("purple_wool");
    public static final Block PURPLE_WOOL_SLAB = game("purple_wool_slab");
    public static final Block PURPLE_WOOL_STAIRS = game("purple_wool_stairs");
    public static final Block PURPUR_BLOCK = game("purpur_block");
    public static final Block PURPUR_PILLAR = game("purpur_pillar");
    public static final Block PURPUR_SLAB = game("purpur_slab");
    public static final Block PURPUR_STAIRS = game("purpur_stairs");
    public static final Block QUARTZ_BLOCK = game("quartz_block");
    public static final Block QUARTZ_BRICKS = game("quartz_bricks");
    public static final Block QUARTZ_PILLAR = game("quartz_pillar");
    public static final Block QUARTZ_SLAB = game("quartz_slab");
    public static final Block QUARTZ_STAIRS = game("quartz_stairs");
    public static final Block RAIL = game("rail");
    public static final Block RAW_COPPER_BLOCK = game("raw_copper_block");
    public static final Block RAW_GOLD_BLOCK = game("raw_gold_block");
    public static final Block RAW_IRON_BLOCK = game("raw_iron_block");
    public static final Block RED_BANNER = game("red_banner");
    public static final Block RED_BED = game("red_bed");
    public static final Block RED_CANDLE = game("red_candle");
    public static final Block RED_CANDLE_CAKE = game("red_candle_cake");
    public static final Block RED_CARPET = game("red_carpet");
    public static final Block RED_CONCRETE = game("red_concrete");
    public static final Block RED_CONCRETE_POWDER = game("red_concrete_powder");
    public static final Block RED_CONCRETE_SLAB = game("red_concrete_slab");
    public static final Block RED_CONCRETE_STAIRS = game("red_concrete_stairs");
    public static final Block RED_GLAZED_TERRACOTTA = game("red_glazed_terracotta");
    public static final Block RED_MUSHROOM = game("red_mushroom");
    public static final Block RED_MUSHROOM_BLOCK = game("red_mushroom_block");
    public static final Block RED_NETHER_BRICK_SLAB = game("red_nether_brick_slab");
    public static final Block RED_NETHER_BRICK_STAIRS = game("red_nether_brick_stairs");
    public static final Block RED_NETHER_BRICK_WALL = game("red_nether_brick_wall");
    public static final Block RED_NETHER_BRICKS = game("red_nether_bricks");
    public static final Block RED_POPLAR_LEAVES = game("red_poplar_leaves");
    public static final Block RED_SAND = game("red_sand");
    public static final Block RED_SANDSTONE = game("red_sandstone");
    public static final Block RED_SANDSTONE_SLAB = game("red_sandstone_slab");
    public static final Block RED_SANDSTONE_STAIRS = game("red_sandstone_stairs");
    public static final Block RED_SANDSTONE_WALL = game("red_sandstone_wall");
    public static final Block RED_SHRUB = game("red_shrub");
    public static final Block RED_SHULKER_BOX = game("red_shulker_box");
    public static final Block RED_STAINED_GLASS = game("red_stained_glass");
    public static final Block RED_STAINED_GLASS_PANE = game("red_stained_glass_pane");
    public static final Block RED_TERRACOTTA = game("red_terracotta");
    public static final Block RED_TULIP = game("red_tulip");
    public static final Block RED_WALL_BANNER = game("red_wall_banner");
    public static final Block RED_WOOL = game("red_wool");
    public static final Block RED_WOOL_SLAB = game("red_wool_slab");
    public static final Block RED_WOOL_STAIRS = game("red_wool_stairs");
    public static final Block REDSTONE_LAMP = game("redstone_lamp");
    public static final Block REDSTONE_ORE = game("redstone_ore");
    public static final Block REDSTONE_TORCH = game("redstone_torch");
    public static final Block REDSTONE_WALL_TORCH = game("redstone_wall_torch");
    public static final Block REDSTONE_WIRE = game("redstone_wire");
    public static final Block REINFORCED_DEEPSLATE = game("reinforced_deepslate");
    public static final Block REPEATER = game("repeater");
    public static final Block REPEATING_COMMAND_BLOCK = game("repeating_command_block");
    public static final Block RESIN_BLOCK = game("resin_block");
    public static final Block RESIN_BRICK_SLAB = game("resin_brick_slab");
    public static final Block RESIN_BRICK_STAIRS = game("resin_brick_stairs");
    public static final Block RESIN_BRICK_WALL = game("resin_brick_wall");
    public static final Block RESIN_BRICKS = game("resin_bricks");
    public static final Block RESIN_CLUMP = game("resin_clump");
    public static final Block RESPAWN_ANCHOR = game("respawn_anchor");
    public static final Block ROOTED_DIRT = game("rooted_dirt");
    public static final Block ROSE_BUSH = game("rose_bush");
    public static final Block SANDSTONE = game("sandstone");
    public static final Block SANDSTONE_SLAB = game("sandstone_slab");
    public static final Block SANDSTONE_STAIRS = game("sandstone_stairs");
    public static final Block SANDSTONE_WALL = game("sandstone_wall");
    public static final Block SCAFFOLDING = game("scaffolding");
    public static final Block SCULK = game("sculk");
    public static final Block SCULK_CATALYST = game("sculk_catalyst");
    public static final Block SCULK_SENSOR = game("sculk_sensor");
    public static final Block SCULK_SHRIEKER = game("sculk_shrieker");
    public static final Block SCULK_VEIN = game("sculk_vein");
    public static final Block SEA_LANTERN = game("sea_lantern");
    public static final Block SEA_PICKLE = game("sea_pickle");
    public static final Block SEAGRASS = game("seagrass");
    public static final Block SHELF_MUSHROOM = game("shelf_mushroom");
    public static final Block SHORT_DRY_GRASS = game("short_dry_grass");
    public static final Block SHORT_GRASS = game("short_grass");
    public static final Block SHULKER_BOX = game("shulker_box");
    public static final Block SKELETON_SKULL = game("skeleton_skull");
    public static final Block SKELETON_WALL_SKULL = game("skeleton_wall_skull");
    public static final Block SLIME_BLOCK = game("slime_block");
    public static final Block SMALL_AMETHYST_BUD = game("small_amethyst_bud");
    public static final Block SMALL_DRIPLEAF = game("small_dripleaf");
    public static final Block SMOOTH_BASALT = game("smooth_basalt");
    public static final Block SMOOTH_QUARTZ = game("smooth_quartz");
    public static final Block SMOOTH_QUARTZ_SLAB = game("smooth_quartz_slab");
    public static final Block SMOOTH_QUARTZ_STAIRS = game("smooth_quartz_stairs");
    public static final Block SMOOTH_RED_SANDSTONE = game("smooth_red_sandstone");
    public static final Block SMOOTH_RED_SANDSTONE_SLAB = game("smooth_red_sandstone_slab");
    public static final Block SMOOTH_RED_SANDSTONE_STAIRS = game("smooth_red_sandstone_stairs");
    public static final Block SMOOTH_SANDSTONE = game("smooth_sandstone");
    public static final Block SMOOTH_SANDSTONE_SLAB = game("smooth_sandstone_slab");
    public static final Block SMOOTH_SANDSTONE_STAIRS = game("smooth_sandstone_stairs");
    public static final Block SMOOTH_STONE = game("smooth_stone");
    public static final Block SMOOTH_STONE_SLAB = game("smooth_stone_slab");
    public static final Block SNIFFER_EGG = game("sniffer_egg");
    public static final Block SNOW = game("snow");
    public static final Block SNOW_BLOCK = game("snow_block");
    public static final Block SOUL_FIRE = game("soul_fire");
    public static final Block SOUL_LANTERN = game("soul_lantern");
    public static final Block SOUL_SAND = game("soul_sand");
    public static final Block SOUL_SOIL = game("soul_soil");
    public static final Block SOUL_TORCH = game("soul_torch");
    public static final Block SOUL_WALL_TORCH = game("soul_wall_torch");
    public static final Block SPAWNER = game("spawner");
    public static final Block SPORE_BLOSSOM = game("spore_blossom");
    public static final Block SPRUCE_BUTTON = game("spruce_button");
    public static final Block SPRUCE_DOOR = game("spruce_door");
    public static final Block SPRUCE_FENCE = game("spruce_fence");
    public static final Block SPRUCE_FENCE_GATE = game("spruce_fence_gate");
    public static final Block SPRUCE_HANGING_SIGN = game("spruce_hanging_sign");
    public static final Block SPRUCE_PLANKS = game("spruce_planks");
    public static final Block SPRUCE_PRESSURE_PLATE = game("spruce_pressure_plate");
    public static final Block SPRUCE_SHELF = game("spruce_shelf");
    public static final Block SPRUCE_SIGN = game("spruce_sign");
    public static final Block SPRUCE_SLAB = game("spruce_slab");
    public static final Block SPRUCE_STAIRS = game("spruce_stairs");
    public static final Block SPRUCE_TRAPDOOR = game("spruce_trapdoor");
    public static final Block SPRUCE_WALL_HANGING_SIGN = game("spruce_wall_hanging_sign");
    public static final Block SPRUCE_WALL_SIGN = game("spruce_wall_sign");
    public static final Block SPRUCE_WOOD = game("spruce_wood");
    public static final Block STICKY_PISTON = game("sticky_piston");
    public static final Block STONE_BRICK_SLAB = game("stone_brick_slab");
    public static final Block STONE_BRICK_STAIRS = game("stone_brick_stairs");
    public static final Block STONE_BRICK_WALL = game("stone_brick_wall");
    public static final Block STONE_BRICKS = game("stone_bricks");
    public static final Block STONE_BUTTON = game("stone_button");
    public static final Block STONE_PRESSURE_PLATE = game("stone_pressure_plate");
    public static final Block STONE_SLAB = game("stone_slab");
    public static final Block STONE_STAIRS = game("stone_stairs");
    public static final Block STRAW_BED = game("straw_bed");
    public static final Block STRIPPED_ACACIA_LOG = game("stripped_acacia_log");
    public static final Block STRIPPED_ACACIA_WOOD = game("stripped_acacia_wood");
    public static final Block STRIPPED_BAMBOO_BLOCK = game("stripped_bamboo_block");
    public static final Block STRIPPED_BIRCH_LOG = game("stripped_birch_log");
    public static final Block STRIPPED_BIRCH_WOOD = game("stripped_birch_wood");
    public static final Block STRIPPED_CHERRY_LOG = game("stripped_cherry_log");
    public static final Block STRIPPED_CHERRY_WOOD = game("stripped_cherry_wood");
    public static final Block STRIPPED_CRIMSON_HYPHAE = game("stripped_crimson_hyphae");
    public static final Block STRIPPED_CRIMSON_STEM = game("stripped_crimson_stem");
    public static final Block STRIPPED_DARK_OAK_LOG = game("stripped_dark_oak_log");
    public static final Block STRIPPED_DARK_OAK_WOOD = game("stripped_dark_oak_wood");
    public static final Block STRIPPED_JUNGLE_LOG = game("stripped_jungle_log");
    public static final Block STRIPPED_JUNGLE_WOOD = game("stripped_jungle_wood");
    public static final Block STRIPPED_MANGROVE_LOG = game("stripped_mangrove_log");
    public static final Block STRIPPED_MANGROVE_WOOD = game("stripped_mangrove_wood");
    public static final Block STRIPPED_OAK_LOG = game("stripped_oak_log");
    public static final Block STRIPPED_OAK_WOOD = game("stripped_oak_wood");
    public static final Block STRIPPED_PALE_OAK_LOG = game("stripped_pale_oak_log");
    public static final Block STRIPPED_PALE_OAK_WOOD = game("stripped_pale_oak_wood");
    public static final Block STRIPPED_POPLAR_LOG = game("stripped_poplar_log");
    public static final Block STRIPPED_POPLAR_WOOD = game("stripped_poplar_wood");
    public static final Block STRIPPED_SPRUCE_LOG = game("stripped_spruce_log");
    public static final Block STRIPPED_SPRUCE_WOOD = game("stripped_spruce_wood");
    public static final Block STRIPPED_WARPED_HYPHAE = game("stripped_warped_hyphae");
    public static final Block STRIPPED_WARPED_STEM = game("stripped_warped_stem");
    public static final Block STRUCTURE_BLOCK = game("structure_block");
    public static final Block STRUCTURE_VOID = game("structure_void");
    public static final Block SULFUR = game("sulfur");
    public static final Block SULFUR_BRICK_SLAB = game("sulfur_brick_slab");
    public static final Block SULFUR_BRICK_STAIRS = game("sulfur_brick_stairs");
    public static final Block SULFUR_BRICK_WALL = game("sulfur_brick_wall");
    public static final Block SULFUR_BRICKS = game("sulfur_bricks");
    public static final Block SULFUR_SLAB = game("sulfur_slab");
    public static final Block SULFUR_SPIKE = game("sulfur_spike");
    public static final Block SULFUR_STAIRS = game("sulfur_stairs");
    public static final Block SULFUR_WALL = game("sulfur_wall");
    public static final Block SUNFLOWER = game("sunflower");
    // Suspicious gravel and sand are brushable blocks, with or without the game's data (D-281: Lootr casts them).
    public static final Block SUSPICIOUS_GRAVEL = register("suspicious_gravel", p -> new BrushableBlock(GRAVEL,
            net.minecraft.sounds.SoundEvents.BRUSH_GRAVEL, net.minecraft.sounds.SoundEvents.BRUSH_GRAVEL_COMPLETED, p));
    public static final Block SUSPICIOUS_SAND = register("suspicious_sand", p -> new BrushableBlock(SAND,
            net.minecraft.sounds.SoundEvents.BRUSH_SAND, net.minecraft.sounds.SoundEvents.BRUSH_SAND_COMPLETED, p));
    public static final Block SWEET_BERRY_BUSH = game("sweet_berry_bush");
    public static final Block TALL_DRY_GRASS = game("tall_dry_grass");
    public static final Block TALL_GRASS = game("tall_grass");
    public static final Block TALL_SEAGRASS = game("tall_seagrass");
    public static final Block TARGET = game("target");
    public static final Block TERRACOTTA = game("terracotta");
    public static final Block TEST_BLOCK = game("test_block");
    public static final Block TEST_INSTANCE_BLOCK = game("test_instance_block");
    public static final Block TINTED_GLASS = game("tinted_glass");
    public static final Block TNT = game("tnt");
    public static final Block TORCH = game("torch");
    public static final Block TORCHFLOWER = game("torchflower");
    public static final Block TRAPPED_CHEST = game("trapped_chest");
    public static final Block TRIAL_SPAWNER = game("trial_spawner");
    public static final Block TRIPWIRE = game("tripwire");
    public static final Block TRIPWIRE_HOOK = game("tripwire_hook");
    public static final Block TUBE_CORAL = game("tube_coral");
    public static final Block TUBE_CORAL_BLOCK = game("tube_coral_block");
    public static final Block TUBE_CORAL_FAN = game("tube_coral_fan");
    public static final Block TUBE_CORAL_WALL_FAN = game("tube_coral_wall_fan");
    public static final Block TUFF = game("tuff");
    public static final Block TUFF_BRICK_SLAB = game("tuff_brick_slab");
    public static final Block TUFF_BRICK_STAIRS = game("tuff_brick_stairs");
    public static final Block TUFF_BRICK_WALL = game("tuff_brick_wall");
    public static final Block TUFF_BRICKS = game("tuff_bricks");
    public static final Block TUFF_SLAB = game("tuff_slab");
    public static final Block TUFF_STAIRS = game("tuff_stairs");
    public static final Block TUFF_WALL = game("tuff_wall");
    public static final Block TURTLE_EGG = game("turtle_egg");
    public static final Block TWISTING_VINES_PLANT = game("twisting_vines_plant");
    public static final Block VAULT = game("vault");
    public static final Block VERDANT_FROGLIGHT = game("verdant_froglight");
    public static final Block VINE = register("vine", VineBlock::new);
    public static final Block WALL_TORCH = game("wall_torch");
    public static final Block WARPED_BUTTON = game("warped_button");
    public static final Block WARPED_DOOR = game("warped_door");
    public static final Block WARPED_FENCE = game("warped_fence");
    public static final Block WARPED_FENCE_GATE = game("warped_fence_gate");
    public static final Block WARPED_FUNGUS = game("warped_fungus");
    public static final Block WARPED_HANGING_SIGN = game("warped_hanging_sign");
    public static final Block WARPED_HYPHAE = game("warped_hyphae");
    public static final Block WARPED_NYLIUM = game("warped_nylium");
    public static final Block WARPED_PLANKS = game("warped_planks");
    public static final Block WARPED_PRESSURE_PLATE = game("warped_pressure_plate");
    public static final Block WARPED_ROOTS = game("warped_roots");
    public static final Block WARPED_SHELF = game("warped_shelf");
    public static final Block WARPED_SIGN = game("warped_sign");
    public static final Block WARPED_SLAB = game("warped_slab");
    public static final Block WARPED_STAIRS = game("warped_stairs");
    public static final Block WARPED_STEM = game("warped_stem");
    public static final Block WARPED_TRAPDOOR = game("warped_trapdoor");
    public static final Block WARPED_WALL_HANGING_SIGN = game("warped_wall_hanging_sign");
    public static final Block WARPED_WALL_SIGN = game("warped_wall_sign");
    public static final Block WARPED_WART_BLOCK = game("warped_wart_block");
    public static final Block WAXED_CHISELED_COPPER = game("waxed_chiseled_copper");
    public static final Block WAXED_COPPER_BARS = game("waxed_copper_bars");
    public static final Block WAXED_COPPER_BLOCK = game("waxed_copper_block");
    public static final Block WAXED_COPPER_BULB = game("waxed_copper_bulb");
    public static final Block WAXED_COPPER_CHAIN = game("waxed_copper_chain");
    public static final Block WAXED_COPPER_CHEST = game("waxed_copper_chest");
    public static final Block WAXED_COPPER_DOOR = game("waxed_copper_door");
    public static final Block WAXED_COPPER_GOLEM_STATUE = game("waxed_copper_golem_statue");
    public static final Block WAXED_COPPER_GRATE = game("waxed_copper_grate");
    public static final Block WAXED_COPPER_LANTERN = game("waxed_copper_lantern");
    public static final Block WAXED_COPPER_TRAPDOOR = game("waxed_copper_trapdoor");
    public static final Block WAXED_CUT_COPPER = game("waxed_cut_copper");
    public static final Block WAXED_CUT_COPPER_SLAB = game("waxed_cut_copper_slab");
    public static final Block WAXED_CUT_COPPER_STAIRS = game("waxed_cut_copper_stairs");
    public static final Block WAXED_EXPOSED_CHISELED_COPPER = game("waxed_exposed_chiseled_copper");
    public static final Block WAXED_EXPOSED_COPPER = game("waxed_exposed_copper");
    public static final Block WAXED_EXPOSED_COPPER_BARS = game("waxed_exposed_copper_bars");
    public static final Block WAXED_EXPOSED_COPPER_BULB = game("waxed_exposed_copper_bulb");
    public static final Block WAXED_EXPOSED_COPPER_CHAIN = game("waxed_exposed_copper_chain");
    public static final Block WAXED_EXPOSED_COPPER_CHEST = game("waxed_exposed_copper_chest");
    public static final Block WAXED_EXPOSED_COPPER_DOOR = game("waxed_exposed_copper_door");
    public static final Block WAXED_EXPOSED_COPPER_GOLEM_STATUE = game("waxed_exposed_copper_golem_statue");
    public static final Block WAXED_EXPOSED_COPPER_GRATE = game("waxed_exposed_copper_grate");
    public static final Block WAXED_EXPOSED_COPPER_LANTERN = game("waxed_exposed_copper_lantern");
    public static final Block WAXED_EXPOSED_COPPER_TRAPDOOR = game("waxed_exposed_copper_trapdoor");
    public static final Block WAXED_EXPOSED_CUT_COPPER = game("waxed_exposed_cut_copper");
    public static final Block WAXED_EXPOSED_CUT_COPPER_SLAB = game("waxed_exposed_cut_copper_slab");
    public static final Block WAXED_EXPOSED_CUT_COPPER_STAIRS = game("waxed_exposed_cut_copper_stairs");
    public static final Block WAXED_EXPOSED_LIGHTNING_ROD = game("waxed_exposed_lightning_rod");
    public static final Block WAXED_LIGHTNING_ROD = game("waxed_lightning_rod");
    public static final Block WAXED_OXIDIZED_CHISELED_COPPER = game("waxed_oxidized_chiseled_copper");
    public static final Block WAXED_OXIDIZED_COPPER = game("waxed_oxidized_copper");
    public static final Block WAXED_OXIDIZED_COPPER_BARS = game("waxed_oxidized_copper_bars");
    public static final Block WAXED_OXIDIZED_COPPER_BULB = game("waxed_oxidized_copper_bulb");
    public static final Block WAXED_OXIDIZED_COPPER_CHAIN = game("waxed_oxidized_copper_chain");
    public static final Block WAXED_OXIDIZED_COPPER_CHEST = game("waxed_oxidized_copper_chest");
    public static final Block WAXED_OXIDIZED_COPPER_DOOR = game("waxed_oxidized_copper_door");
    public static final Block WAXED_OXIDIZED_COPPER_GOLEM_STATUE = game("waxed_oxidized_copper_golem_statue");
    public static final Block WAXED_OXIDIZED_COPPER_GRATE = game("waxed_oxidized_copper_grate");
    public static final Block WAXED_OXIDIZED_COPPER_LANTERN = game("waxed_oxidized_copper_lantern");
    public static final Block WAXED_OXIDIZED_COPPER_TRAPDOOR = game("waxed_oxidized_copper_trapdoor");
    public static final Block WAXED_OXIDIZED_CUT_COPPER = game("waxed_oxidized_cut_copper");
    public static final Block WAXED_OXIDIZED_CUT_COPPER_SLAB = game("waxed_oxidized_cut_copper_slab");
    public static final Block WAXED_OXIDIZED_CUT_COPPER_STAIRS = game("waxed_oxidized_cut_copper_stairs");
    public static final Block WAXED_OXIDIZED_LIGHTNING_ROD = game("waxed_oxidized_lightning_rod");
    public static final Block WAXED_WEATHERED_CHISELED_COPPER = game("waxed_weathered_chiseled_copper");
    public static final Block WAXED_WEATHERED_COPPER = game("waxed_weathered_copper");
    public static final Block WAXED_WEATHERED_COPPER_BARS = game("waxed_weathered_copper_bars");
    public static final Block WAXED_WEATHERED_COPPER_BULB = game("waxed_weathered_copper_bulb");
    public static final Block WAXED_WEATHERED_COPPER_CHAIN = game("waxed_weathered_copper_chain");
    public static final Block WAXED_WEATHERED_COPPER_CHEST = game("waxed_weathered_copper_chest");
    public static final Block WAXED_WEATHERED_COPPER_DOOR = game("waxed_weathered_copper_door");
    public static final Block WAXED_WEATHERED_COPPER_GOLEM_STATUE = game("waxed_weathered_copper_golem_statue");
    public static final Block WAXED_WEATHERED_COPPER_GRATE = game("waxed_weathered_copper_grate");
    public static final Block WAXED_WEATHERED_COPPER_LANTERN = game("waxed_weathered_copper_lantern");
    public static final Block WAXED_WEATHERED_COPPER_TRAPDOOR = game("waxed_weathered_copper_trapdoor");
    public static final Block WAXED_WEATHERED_CUT_COPPER = game("waxed_weathered_cut_copper");
    public static final Block WAXED_WEATHERED_CUT_COPPER_SLAB = game("waxed_weathered_cut_copper_slab");
    public static final Block WAXED_WEATHERED_CUT_COPPER_STAIRS = game("waxed_weathered_cut_copper_stairs");
    public static final Block WAXED_WEATHERED_LIGHTNING_ROD = game("waxed_weathered_lightning_rod");
    public static final Block WEATHERED_CHISELED_COPPER = game("weathered_chiseled_copper");
    public static final Block WEATHERED_COPPER = game("weathered_copper");
    public static final Block WEATHERED_COPPER_BARS = game("weathered_copper_bars");
    public static final Block WEATHERED_COPPER_BULB = game("weathered_copper_bulb");
    public static final Block WEATHERED_COPPER_CHAIN = game("weathered_copper_chain");
    public static final Block WEATHERED_COPPER_CHEST = game("weathered_copper_chest");
    public static final Block WEATHERED_COPPER_DOOR = game("weathered_copper_door");
    public static final Block WEATHERED_COPPER_GOLEM_STATUE = game("weathered_copper_golem_statue");
    public static final Block WEATHERED_COPPER_GRATE = game("weathered_copper_grate");
    public static final Block WEATHERED_COPPER_LANTERN = game("weathered_copper_lantern");
    public static final Block WEATHERED_COPPER_TRAPDOOR = game("weathered_copper_trapdoor");
    public static final Block WEATHERED_CUT_COPPER = game("weathered_cut_copper");
    public static final Block WEATHERED_CUT_COPPER_SLAB = game("weathered_cut_copper_slab");
    public static final Block WEATHERED_CUT_COPPER_STAIRS = game("weathered_cut_copper_stairs");
    public static final Block WEATHERED_LIGHTNING_ROD = game("weathered_lightning_rod");
    public static final Block WEEPING_VINES_PLANT = game("weeping_vines_plant");
    public static final Block WHITE_BANNER = game("white_banner");
    public static final Block WHITE_BED = game("white_bed");
    public static final Block WHITE_CANDLE = game("white_candle");
    public static final Block WHITE_CANDLE_CAKE = game("white_candle_cake");
    public static final Block WHITE_CARPET = game("white_carpet");
    public static final Block WHITE_CONCRETE = game("white_concrete");
    public static final Block WHITE_CONCRETE_POWDER = game("white_concrete_powder");
    public static final Block WHITE_CONCRETE_SLAB = game("white_concrete_slab");
    public static final Block WHITE_CONCRETE_STAIRS = game("white_concrete_stairs");
    public static final Block WHITE_GLAZED_TERRACOTTA = game("white_glazed_terracotta");
    public static final Block WHITE_SHULKER_BOX = game("white_shulker_box");
    public static final Block WHITE_STAINED_GLASS = game("white_stained_glass");
    public static final Block WHITE_STAINED_GLASS_PANE = game("white_stained_glass_pane");
    public static final Block WHITE_TERRACOTTA = game("white_terracotta");
    public static final Block WHITE_TULIP = game("white_tulip");
    public static final Block WHITE_WALL_BANNER = game("white_wall_banner");
    public static final Block WHITE_WOOL = game("white_wool");
    public static final Block WHITE_WOOL_SLAB = game("white_wool_slab");
    public static final Block WHITE_WOOL_STAIRS = game("white_wool_stairs");
    public static final Block WILDFLOWERS = game("wildflowers");
    public static final Block WITHER_ROSE = game("wither_rose");
    public static final Block WITHER_SKELETON_SKULL = game("wither_skeleton_skull");
    public static final Block WITHER_SKELETON_WALL_SKULL = game("wither_skeleton_wall_skull");
    public static final Block YELLOW_BANNER = game("yellow_banner");
    public static final Block YELLOW_BED = game("yellow_bed");
    public static final Block YELLOW_CANDLE = game("yellow_candle");
    public static final Block YELLOW_CANDLE_CAKE = game("yellow_candle_cake");
    public static final Block YELLOW_CARPET = game("yellow_carpet");
    public static final Block YELLOW_CONCRETE = game("yellow_concrete");
    public static final Block YELLOW_CONCRETE_POWDER = game("yellow_concrete_powder");
    public static final Block YELLOW_CONCRETE_SLAB = game("yellow_concrete_slab");
    public static final Block YELLOW_CONCRETE_STAIRS = game("yellow_concrete_stairs");
    public static final Block YELLOW_GLAZED_TERRACOTTA = game("yellow_glazed_terracotta");
    public static final Block YELLOW_POPLAR_LEAVES = game("yellow_poplar_leaves");
    public static final Block YELLOW_SHULKER_BOX = game("yellow_shulker_box");
    public static final Block YELLOW_STAINED_GLASS = game("yellow_stained_glass");
    public static final Block YELLOW_STAINED_GLASS_PANE = game("yellow_stained_glass_pane");
    public static final Block YELLOW_TERRACOTTA = game("yellow_terracotta");
    public static final Block YELLOW_WALL_BANNER = game("yellow_wall_banner");
    public static final Block YELLOW_WOOL = game("yellow_wool");
    public static final Block YELLOW_WOOL_SLAB = game("yellow_wool_slab");
    public static final Block YELLOW_WOOL_STAIRS = game("yellow_wool_stairs");
    public static final Block ZOMBIE_HEAD = game("zombie_head");
    public static final Block ZOMBIE_WALL_HEAD = game("zombie_wall_head");

    // The game's colour collections: each kind's sixteen dyed blocks, in the dyes' order.
    public static final ColorCollection<Block> BED = new ColorCollection<>(WHITE_BED, ORANGE_BED, MAGENTA_BED, LIGHT_BLUE_BED, YELLOW_BED, LIME_BED, PINK_BED, GRAY_BED, LIGHT_GRAY_BED, CYAN_BED, PURPLE_BED, BLUE_BED, BROWN_BED, GREEN_BED, RED_BED, BLACK_BED);
    public static final ColorCollection<Block> WOOL = new ColorCollection<>(WHITE_WOOL, ORANGE_WOOL, MAGENTA_WOOL, LIGHT_BLUE_WOOL, YELLOW_WOOL, LIME_WOOL, PINK_WOOL, GRAY_WOOL, LIGHT_GRAY_WOOL, CYAN_WOOL, PURPLE_WOOL, BLUE_WOOL, BROWN_WOOL, GREEN_WOOL, RED_WOOL, BLACK_WOOL);
    public static final ColorCollection<Block> WOOL_STAIRS = new ColorCollection<>(WHITE_WOOL_STAIRS, ORANGE_WOOL_STAIRS, MAGENTA_WOOL_STAIRS, LIGHT_BLUE_WOOL_STAIRS, YELLOW_WOOL_STAIRS, LIME_WOOL_STAIRS, PINK_WOOL_STAIRS, GRAY_WOOL_STAIRS, LIGHT_GRAY_WOOL_STAIRS, CYAN_WOOL_STAIRS, PURPLE_WOOL_STAIRS, BLUE_WOOL_STAIRS, BROWN_WOOL_STAIRS, GREEN_WOOL_STAIRS, RED_WOOL_STAIRS, BLACK_WOOL_STAIRS);
    public static final ColorCollection<Block> WOOL_SLAB = new ColorCollection<>(WHITE_WOOL_SLAB, ORANGE_WOOL_SLAB, MAGENTA_WOOL_SLAB, LIGHT_BLUE_WOOL_SLAB, YELLOW_WOOL_SLAB, LIME_WOOL_SLAB, PINK_WOOL_SLAB, GRAY_WOOL_SLAB, LIGHT_GRAY_WOOL_SLAB, CYAN_WOOL_SLAB, PURPLE_WOOL_SLAB, BLUE_WOOL_SLAB, BROWN_WOOL_SLAB, GREEN_WOOL_SLAB, RED_WOOL_SLAB, BLACK_WOOL_SLAB);
    public static final ColorCollection<Block> STAINED_GLASS = new ColorCollection<>(WHITE_STAINED_GLASS, ORANGE_STAINED_GLASS, MAGENTA_STAINED_GLASS, LIGHT_BLUE_STAINED_GLASS, YELLOW_STAINED_GLASS, LIME_STAINED_GLASS, PINK_STAINED_GLASS, GRAY_STAINED_GLASS, LIGHT_GRAY_STAINED_GLASS, CYAN_STAINED_GLASS, PURPLE_STAINED_GLASS, BLUE_STAINED_GLASS, BROWN_STAINED_GLASS, GREEN_STAINED_GLASS, RED_STAINED_GLASS, BLACK_STAINED_GLASS);
    public static final ColorCollection<Block> DYED_TERRACOTTA = new ColorCollection<>(WHITE_TERRACOTTA, ORANGE_TERRACOTTA, MAGENTA_TERRACOTTA, LIGHT_BLUE_TERRACOTTA, YELLOW_TERRACOTTA, LIME_TERRACOTTA, PINK_TERRACOTTA, GRAY_TERRACOTTA, LIGHT_GRAY_TERRACOTTA, CYAN_TERRACOTTA, PURPLE_TERRACOTTA, BLUE_TERRACOTTA, BROWN_TERRACOTTA, GREEN_TERRACOTTA, RED_TERRACOTTA, BLACK_TERRACOTTA);
    public static final ColorCollection<Block> STAINED_GLASS_PANE = new ColorCollection<>(WHITE_STAINED_GLASS_PANE, ORANGE_STAINED_GLASS_PANE, MAGENTA_STAINED_GLASS_PANE, LIGHT_BLUE_STAINED_GLASS_PANE, YELLOW_STAINED_GLASS_PANE, LIME_STAINED_GLASS_PANE, PINK_STAINED_GLASS_PANE, GRAY_STAINED_GLASS_PANE, LIGHT_GRAY_STAINED_GLASS_PANE, CYAN_STAINED_GLASS_PANE, PURPLE_STAINED_GLASS_PANE, BLUE_STAINED_GLASS_PANE, BROWN_STAINED_GLASS_PANE, GREEN_STAINED_GLASS_PANE, RED_STAINED_GLASS_PANE, BLACK_STAINED_GLASS_PANE);
    public static final ColorCollection<Block> CARPET = new ColorCollection<>(WHITE_CARPET, ORANGE_CARPET, MAGENTA_CARPET, LIGHT_BLUE_CARPET, YELLOW_CARPET, LIME_CARPET, PINK_CARPET, GRAY_CARPET, LIGHT_GRAY_CARPET, CYAN_CARPET, PURPLE_CARPET, BLUE_CARPET, BROWN_CARPET, GREEN_CARPET, RED_CARPET, BLACK_CARPET);
    public static final ColorCollection<Block> BANNER = new ColorCollection<>(WHITE_BANNER, ORANGE_BANNER, MAGENTA_BANNER, LIGHT_BLUE_BANNER, YELLOW_BANNER, LIME_BANNER, PINK_BANNER, GRAY_BANNER, LIGHT_GRAY_BANNER, CYAN_BANNER, PURPLE_BANNER, BLUE_BANNER, BROWN_BANNER, GREEN_BANNER, RED_BANNER, BLACK_BANNER);
    public static final ColorCollection<Block> WALL_BANNER = new ColorCollection<>(WHITE_WALL_BANNER, ORANGE_WALL_BANNER, MAGENTA_WALL_BANNER, LIGHT_BLUE_WALL_BANNER, YELLOW_WALL_BANNER, LIME_WALL_BANNER, PINK_WALL_BANNER, GRAY_WALL_BANNER, LIGHT_GRAY_WALL_BANNER, CYAN_WALL_BANNER, PURPLE_WALL_BANNER, BLUE_WALL_BANNER, BROWN_WALL_BANNER, GREEN_WALL_BANNER, RED_WALL_BANNER, BLACK_WALL_BANNER);
    public static final ColorCollection<Block> DYED_SHULKER_BOX = new ColorCollection<>(WHITE_SHULKER_BOX, ORANGE_SHULKER_BOX, MAGENTA_SHULKER_BOX, LIGHT_BLUE_SHULKER_BOX, YELLOW_SHULKER_BOX, LIME_SHULKER_BOX, PINK_SHULKER_BOX, GRAY_SHULKER_BOX, LIGHT_GRAY_SHULKER_BOX, CYAN_SHULKER_BOX, PURPLE_SHULKER_BOX, BLUE_SHULKER_BOX, BROWN_SHULKER_BOX, GREEN_SHULKER_BOX, RED_SHULKER_BOX, BLACK_SHULKER_BOX);
    public static final ColorCollection<Block> GLAZED_TERRACOTTA = new ColorCollection<>(WHITE_GLAZED_TERRACOTTA, ORANGE_GLAZED_TERRACOTTA, MAGENTA_GLAZED_TERRACOTTA, LIGHT_BLUE_GLAZED_TERRACOTTA, YELLOW_GLAZED_TERRACOTTA, LIME_GLAZED_TERRACOTTA, PINK_GLAZED_TERRACOTTA, GRAY_GLAZED_TERRACOTTA, LIGHT_GRAY_GLAZED_TERRACOTTA, CYAN_GLAZED_TERRACOTTA, PURPLE_GLAZED_TERRACOTTA, BLUE_GLAZED_TERRACOTTA, BROWN_GLAZED_TERRACOTTA, GREEN_GLAZED_TERRACOTTA, RED_GLAZED_TERRACOTTA, BLACK_GLAZED_TERRACOTTA);
    public static final ColorCollection<Block> CONCRETE = new ColorCollection<>(WHITE_CONCRETE, ORANGE_CONCRETE, MAGENTA_CONCRETE, LIGHT_BLUE_CONCRETE, YELLOW_CONCRETE, LIME_CONCRETE, PINK_CONCRETE, GRAY_CONCRETE, LIGHT_GRAY_CONCRETE, CYAN_CONCRETE, PURPLE_CONCRETE, BLUE_CONCRETE, BROWN_CONCRETE, GREEN_CONCRETE, RED_CONCRETE, BLACK_CONCRETE);
    public static final ColorCollection<Block> CONCRETE_STAIRS = new ColorCollection<>(WHITE_CONCRETE_STAIRS, ORANGE_CONCRETE_STAIRS, MAGENTA_CONCRETE_STAIRS, LIGHT_BLUE_CONCRETE_STAIRS, YELLOW_CONCRETE_STAIRS, LIME_CONCRETE_STAIRS, PINK_CONCRETE_STAIRS, GRAY_CONCRETE_STAIRS, LIGHT_GRAY_CONCRETE_STAIRS, CYAN_CONCRETE_STAIRS, PURPLE_CONCRETE_STAIRS, BLUE_CONCRETE_STAIRS, BROWN_CONCRETE_STAIRS, GREEN_CONCRETE_STAIRS, RED_CONCRETE_STAIRS, BLACK_CONCRETE_STAIRS);
    public static final ColorCollection<Block> CONCRETE_SLAB = new ColorCollection<>(WHITE_CONCRETE_SLAB, ORANGE_CONCRETE_SLAB, MAGENTA_CONCRETE_SLAB, LIGHT_BLUE_CONCRETE_SLAB, YELLOW_CONCRETE_SLAB, LIME_CONCRETE_SLAB, PINK_CONCRETE_SLAB, GRAY_CONCRETE_SLAB, LIGHT_GRAY_CONCRETE_SLAB, CYAN_CONCRETE_SLAB, PURPLE_CONCRETE_SLAB, BLUE_CONCRETE_SLAB, BROWN_CONCRETE_SLAB, GREEN_CONCRETE_SLAB, RED_CONCRETE_SLAB, BLACK_CONCRETE_SLAB);
    public static final ColorCollection<Block> CONCRETE_POWDER = new ColorCollection<>(WHITE_CONCRETE_POWDER, ORANGE_CONCRETE_POWDER, MAGENTA_CONCRETE_POWDER, LIGHT_BLUE_CONCRETE_POWDER, YELLOW_CONCRETE_POWDER, LIME_CONCRETE_POWDER, PINK_CONCRETE_POWDER, GRAY_CONCRETE_POWDER, LIGHT_GRAY_CONCRETE_POWDER, CYAN_CONCRETE_POWDER, PURPLE_CONCRETE_POWDER, BLUE_CONCRETE_POWDER, BROWN_CONCRETE_POWDER, GREEN_CONCRETE_POWDER, RED_CONCRETE_POWDER, BLACK_CONCRETE_POWDER);
    public static final ColorCollection<Block> DYED_CANDLE = new ColorCollection<>(WHITE_CANDLE, ORANGE_CANDLE, MAGENTA_CANDLE, LIGHT_BLUE_CANDLE, YELLOW_CANDLE, LIME_CANDLE, PINK_CANDLE, GRAY_CANDLE, LIGHT_GRAY_CANDLE, CYAN_CANDLE, PURPLE_CANDLE, BLUE_CANDLE, BROWN_CANDLE, GREEN_CANDLE, RED_CANDLE, BLACK_CANDLE);
    public static final ColorCollection<Block> DYED_CANDLE_CAKE = new ColorCollection<>(WHITE_CANDLE_CAKE, ORANGE_CANDLE_CAKE, MAGENTA_CANDLE_CAKE, LIGHT_BLUE_CANDLE_CAKE, YELLOW_CANDLE_CAKE, LIME_CANDLE_CAKE, PINK_CANDLE_CAKE, GRAY_CANDLE_CAKE, LIGHT_GRAY_CANDLE_CAKE, CYAN_CANDLE_CAKE, PURPLE_CANDLE_CAKE, BLUE_CANDLE_CAKE, BROWN_CANDLE_CAKE, GREEN_CANDLE_CAKE, RED_CANDLE_CAKE, BLACK_CANDLE_CAKE);

    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    public static final net.minecraft.world.level.block.Block OAK_PLANKS = register("oak_planks");
    public static final net.minecraft.world.level.block.Block SPRUCE_SAPLING = register("spruce_sapling");
    public static final net.minecraft.world.level.block.Block BEDROCK = register("bedrock");
    public static final net.minecraft.world.level.block.Block SPRUCE_LOG = register("spruce_log");
    public static final net.minecraft.world.level.block.Block SPRUCE_LEAVES = register("spruce_leaves");
    public static final net.minecraft.world.level.block.Block GLASS = register("glass");
    public static final net.minecraft.world.level.block.Block CRAFTING_TABLE = register("crafting_table");
    public static final net.minecraft.world.level.block.Block CACTUS = register("cactus");
    public static final net.minecraft.world.level.block.Block MELON = register("melon");
    public static final net.minecraft.world.level.block.Block CAULDRON = register("cauldron");
    public static final net.minecraft.world.level.block.Block WATER_CAULDRON = register("water_cauldron");
    public static final net.minecraft.world.level.block.Block LAVA_CAULDRON = register("lava_cauldron");
    public static final net.minecraft.world.level.block.Block END_STONE = register("end_stone");
    public static final net.minecraft.world.level.block.Block DRAGON_EGG = register("dragon_egg");
    public static final net.minecraft.world.level.block.Block POTTED_SPRUCE_SAPLING = register("potted_spruce_sapling");
    public static final net.minecraft.world.level.block.Block REDSTONE_BLOCK = register("redstone_block");
    public static final net.minecraft.world.level.block.Block HOPPER = register("hopper");
    public static final net.minecraft.world.level.block.Block SHROOMLIGHT = register("shroomlight");
    public static final net.minecraft.world.level.block.Block BLACKSTONE = register("blackstone");
    public static final net.minecraft.world.level.block.WeatheringCopperCollection<net.minecraft.world.level.block.Block> COPPER_BLOCK = kiln.Constants.copperBlocks("copper_block");
    // End of what tools/kiln-stubs.py generated.

    // After every block above: the rest of the game's, by the ids its prepared resources list, so the registry holds
    // them all from the start, as vanilla's does (a mod counts them, or looks one up by id).
    static {
        for (String id : kiln.GameRegistries.ids("minecraft:block")) {
            Block.kiln$byId(id);
        }
    }
    // The game's helpers for blocks' properties (a mod reaches them through Fabric's access widener), as the game's.
    public static java.util.function.ToIntFunction<BlockState> litBlockEmission(int light) {
        return state -> state.getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT) ? light : 0;
    }

    public static java.util.function.Function<BlockState, MapColor> waterloggedMapColor(MapColor color) {
        return state -> state.getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.WATERLOGGED)
                ? MapColor.WATER : color;
    }

    public static Boolean never(BlockState state, BlockGetter level, BlockPos pos, EntityType<?> type) {
        return false;
    }

    public static Boolean always(BlockState state, BlockGetter level, BlockPos pos, EntityType<?> type) {
        return true;
    }

    public static Boolean ocelotOrParrot(BlockState state, BlockGetter level, BlockPos pos, EntityType<?> type) {
        return type == EntityType.OCELOT || type == EntityType.PARROT;
    }

    public static boolean always(BlockState state, BlockGetter level, BlockPos pos) {
        return true;
    }

    public static boolean never(BlockState state, BlockGetter level, BlockPos pos) {
        return false;
    }

    public static BlockBehaviour.Properties logProperties(MapColor top, MapColor side, SoundType sound) {
        return BlockBehaviour.Properties.of()
                .mapColor(state -> state.getValue(RotatedPillarBlock.AXIS) == net.minecraft.core.Direction.Axis.Y ? top : side)
                .instrument(net.minecraft.world.level.block.state.properties.NoteBlockInstrument.BASS)
                .strength(2.0F).sound(sound).ignitedByLava();
    }

    public static BlockBehaviour.Properties netherStemProperties(MapColor color) {
        return BlockBehaviour.Properties.of().mapColor(state -> color)
                .instrument(net.minecraft.world.level.block.state.properties.NoteBlockInstrument.BASS)
                .strength(2.0F).sound(SoundType.STEM);
    }

    public static BlockBehaviour.Properties leavesProperties(SoundType sound) {
        return BlockBehaviour.Properties.of().mapColor(MapColor.PLANT).strength(0.2F).randomTicks().sound(sound)
                .noOcclusion().isValidSpawn(Blocks::ocelotOrParrot).isSuffocating(Blocks::never).ignitedByLava()
                .pushReaction(PushReaction.POPPED).isRedstoneConductor(Blocks::never);
    }

    /** As the game's, but a closed box is never told apart from an open one (Kiln has no box's lid). */
    public static BlockBehaviour.Properties shulkerBoxProperties(MapColor color) {
        return BlockBehaviour.Properties.of().mapColor(color).forceSolidOn().strength(2.0F).dynamicShape().noOcclusion()
                .pushReaction(PushReaction.POPPED);
    }

    /** As the game's, but an extended piston is never told apart (Kiln moves no pistons in Java). */
    public static BlockBehaviour.Properties pistonProperties() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(1.5F).isRedstoneConductor(Blocks::never)
                .pushReaction(PushReaction.IMMOVEABLE);
    }

    public static BlockBehaviour.Properties buttonProperties() {
        return BlockBehaviour.Properties.of().noCollision().strength(0.5F).pushReaction(PushReaction.POPPED);
    }

    public static BlockBehaviour.Properties flowerPotProperties() {
        return BlockBehaviour.Properties.of().instabreak().noOcclusion().pushReaction(PushReaction.POPPED);
    }

    public static BlockBehaviour.Properties candleProperties(MapColor color) {
        return BlockBehaviour.Properties.of().mapColor(color).noOcclusion().strength(0.1F).sound(SoundType.CANDLE)
                .lightLevel(state -> state.getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT)
                        ? 3 * state.getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.CANDLES) : 0)
                .pushReaction(PushReaction.POPPED);
    }

    public static BlockBehaviour.Properties wallVariant(Block block, boolean copyLoot) {
        BlockBehaviour.Properties properties = BlockBehaviour.Properties.of().overrideLootTable(block.getLootTable());
        if (copyLoot) {
            properties = properties.overrideDescription(block.getDescriptionId());
        }
        return properties;
    }
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    public static final net.minecraft.world.level.block.Block POTTED_AZALEA = game("potted_azalea");
    public static final net.minecraft.world.level.block.Block POTTED_FLOWERING_AZALEA = game("potted_flowering_azalea");
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    public static final net.minecraft.world.level.block.state.BlockBehaviour.StateArgumentPredicate<net.minecraft.world.phys.AABB> NEAR_PLANE_INTERSECTS_OUTLINE = null;
    public static net.minecraft.core.BlockPos postProcessSelf(net.minecraft.world.level.block.state.BlockState p0, net.minecraft.world.level.BlockGetter p1, net.minecraft.core.BlockPos p2) { kiln.Missing.called("net.minecraft.world.level.block.Blocks.postProcessSelf"); return null; }
    public static net.minecraft.core.BlockPos postProcessAbove(net.minecraft.world.level.block.state.BlockState p0, net.minecraft.world.level.BlockGetter p1, net.minecraft.core.BlockPos p2) { kiln.Missing.called("net.minecraft.world.level.block.Blocks.postProcessAbove"); return null; }
    public static net.minecraft.world.level.block.Block registerLegacyStair(net.minecraft.references.BlockItemId p0, net.minecraft.world.level.block.Block p1) { kiln.Missing.called("net.minecraft.world.level.block.Blocks.registerLegacyStair"); return null; }
    public static net.minecraft.world.level.block.Block registerStair(net.minecraft.references.BlockItemId p0, net.minecraft.world.level.block.Block p1) { kiln.Missing.called("net.minecraft.world.level.block.Blocks.registerStair"); return null; }
    public static net.minecraft.world.level.block.Block registerSlab(net.minecraft.references.BlockItemId p0, net.minecraft.world.level.block.Block p1) { kiln.Missing.called("net.minecraft.world.level.block.Blocks.registerSlab"); return null; }
    public static net.minecraft.world.level.block.Block registerWall(net.minecraft.references.BlockItemId p0, net.minecraft.world.level.block.Block p1) { kiln.Missing.called("net.minecraft.world.level.block.Blocks.registerWall"); return null; }
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    public static final net.minecraft.world.level.block.state.BlockBehaviour.StatePredicate NOT_CLOSED_SHULKER = null;
    public static final net.minecraft.world.level.block.state.BlockBehaviour.StatePredicate NOT_EXTENDED_PISTON = null;
    // End of what tools/kiln-stubs.py generated.
}
