package net.minecraft.world.level.block;

import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

/**
 * Kiln's stand-in for {@code SoundType}: a block's sounds, by the game's ids. Horizon plays a mod block's from its
 * content mod's template; Kiln keeps what a mod gives, and a mod's code that plays one of the game's (a crop's planting
 * sound) has its id.
 */
public class SoundType {
    public static final SoundType WOOD = of(1.0F, 1.0F, "block.wood.break", "block.wood.step", "block.wood.place",
            "block.wood.hit", "block.wood.fall");
    public static final SoundType GRASS = of(1.0F, 1.0F, "block.grass.break", "block.grass.step", "block.grass.place",
            "block.grass.hit", "block.grass.fall");
    public static final SoundType STONE = of(1.0F, 1.0F, "block.stone.break", "block.stone.step", "block.stone.place",
            "block.stone.hit", "block.stone.fall");
    public static final SoundType METAL = of(1.0F, 1.5F, "block.metal.break", "block.metal.step", "block.metal.place",
            "block.metal.hit", "block.metal.fall");
    public static final SoundType GLASS = of(1.0F, 1.0F, "block.glass.break", "block.stone.step", "block.glass.place",
            "block.stone.hit", "block.stone.fall");
    public static final SoundType CROP = of(1.0F, 1.0F, "block.crop.break", "block.grass.step", "item.crop.plant",
            "block.grass.hit", "block.grass.fall");
    public static final SoundType NETHER_WART = of(1.0F, 1.0F, "block.nether_wart.break", "block.stone.step",
            "item.nether_wart.plant", "block.stone.hit", "block.stone.fall");
    public static final SoundType ANVIL = of(0.3F, 1.0F, "block.anvil.break", "block.anvil.step", "block.anvil.place",
            "block.anvil.hit", "block.anvil.fall");
    // The game's other sound types (D-271): each with the sound ids the game names them by (block.<name>.break/step/place/hit/fall).
    // They were null (generated), which stopped every mod that built a block set or block on one at start.
    public static final SoundType DEEPSLATE = named("deepslate");
    public static final SoundType EMPTY = of(1.0F, 1.0F, "intentionally_empty", "intentionally_empty", "intentionally_empty", "intentionally_empty", "intentionally_empty");
    public static final SoundType GRAVEL = named("gravel");
    public static final SoundType LILY_PAD = of(1.0F, 1.0F, "block.grass.break", "block.grass.step", "block.lily_pad.place", "block.grass.hit", "block.grass.fall");
    public static final SoundType WOOL = named("wool");
    public static final SoundType SAND = named("sand");
    public static final SoundType SNOW = named("snow");
    public static final SoundType POWDER_SNOW = named("powder_snow");
    public static final SoundType LADDER = named("ladder");
    public static final SoundType SLIME_BLOCK = named("slime_block");
    public static final SoundType HONEY_BLOCK = named("honey_block");
    public static final SoundType WET_GRASS = named("wet_grass");
    public static final SoundType CORAL_BLOCK = named("coral_block");
    public static final SoundType BAMBOO = named("bamboo");
    public static final SoundType BAMBOO_SAPLING = named("bamboo_sapling");
    public static final SoundType SCAFFOLDING = named("scaffolding");
    public static final SoundType SWEET_BERRY_BUSH = named("sweet_berry_bush");
    public static final SoundType HARD_CROP = of(1.0F, 1.0F, "block.crop.break", "block.grass.step", "item.crop.plant", "block.grass.hit", "block.grass.fall");
    public static final SoundType VINE = named("vine");
    public static final SoundType LANTERN = named("lantern");
    public static final SoundType STEM = named("stem");
    public static final SoundType NYLIUM = named("nylium");
    public static final SoundType FUNGUS = named("fungus");
    public static final SoundType ROOTS = named("roots");
    public static final SoundType SHROOMLIGHT = named("shroomlight");
    public static final SoundType WEEPING_VINES = named("weeping_vines");
    public static final SoundType TWISTING_VINES = named("twisting_vines");
    public static final SoundType SOUL_SAND = named("soul_sand");
    public static final SoundType SOUL_SOIL = named("soul_soil");
    public static final SoundType BASALT = named("basalt");
    public static final SoundType WART_BLOCK = named("wart_block");
    public static final SoundType NETHERRACK = named("netherrack");
    public static final SoundType NETHER_BRICKS = named("nether_bricks");
    public static final SoundType NETHER_SPROUTS = named("nether_sprouts");
    public static final SoundType NETHER_ORE = named("nether_ore");
    public static final SoundType BONE_BLOCK = named("bone_block");
    public static final SoundType NETHERITE_BLOCK = named("netherite_block");
    public static final SoundType ANCIENT_DEBRIS = named("ancient_debris");
    public static final SoundType LODESTONE = named("lodestone");
    public static final SoundType CHAIN = named("chain");
    public static final SoundType NETHER_GOLD_ORE = named("nether_gold_ore");
    public static final SoundType GILDED_BLACKSTONE = named("gilded_blackstone");
    public static final SoundType CANDLE = named("candle");
    public static final SoundType AMETHYST = named("amethyst");
    public static final SoundType AMETHYST_CLUSTER = named("amethyst_cluster");
    public static final SoundType SMALL_AMETHYST_BUD = named("small_amethyst_bud");
    public static final SoundType MEDIUM_AMETHYST_BUD = named("medium_amethyst_bud");
    public static final SoundType LARGE_AMETHYST_BUD = named("large_amethyst_bud");
    public static final SoundType TUFF = named("tuff");
    public static final SoundType TUFF_BRICKS = named("tuff_bricks");
    public static final SoundType POLISHED_TUFF = named("polished_tuff");
    public static final SoundType CALCITE = named("calcite");
    public static final SoundType DRIPSTONE_BLOCK = named("dripstone_block");
    public static final SoundType POINTED_DRIPSTONE = named("pointed_dripstone");
    public static final SoundType COPPER = named("copper");
    public static final SoundType COPPER_BULB = named("copper_bulb");
    public static final SoundType COPPER_GRATE = named("copper_grate");
    public static final SoundType CAVE_VINES = named("cave_vines");
    public static final SoundType SPORE_BLOSSOM = named("spore_blossom");
    public static final SoundType AZALEA = named("azalea");
    public static final SoundType FLOWERING_AZALEA = named("flowering_azalea");
    public static final SoundType MOSS_CARPET = named("moss_carpet");
    public static final SoundType PINK_PETALS = named("pink_petals");
    public static final SoundType LEAF_LITTER = named("leaf_litter");
    public static final SoundType MOSS = named("moss");
    public static final SoundType BIG_DRIPLEAF = named("big_dripleaf");
    public static final SoundType SMALL_DRIPLEAF = named("small_dripleaf");
    public static final SoundType ROOTED_DIRT = named("rooted_dirt");
    public static final SoundType HANGING_ROOTS = named("hanging_roots");
    public static final SoundType AZALEA_LEAVES = named("azalea_leaves");
    public static final SoundType SCULK_SENSOR = named("sculk_sensor");
    public static final SoundType SCULK_CATALYST = named("sculk_catalyst");
    public static final SoundType SCULK = named("sculk");
    public static final SoundType SCULK_VEIN = named("sculk_vein");
    public static final SoundType SCULK_SHRIEKER = named("sculk_shrieker");
    public static final SoundType GLOW_LICHEN = named("glow_lichen");
    public static final SoundType DEEPSLATE_BRICKS = named("deepslate_bricks");
    public static final SoundType DEEPSLATE_TILES = named("deepslate_tiles");
    public static final SoundType POLISHED_DEEPSLATE = named("polished_deepslate");
    public static final SoundType FROGLIGHT = named("froglight");
    public static final SoundType FROGSPAWN = named("frogspawn");
    public static final SoundType MANGROVE_ROOTS = named("mangrove_roots");
    public static final SoundType MUDDY_MANGROVE_ROOTS = named("muddy_mangrove_roots");
    public static final SoundType MUD = named("mud");
    public static final SoundType MUD_BRICKS = named("mud_bricks");
    public static final SoundType PACKED_MUD = named("packed_mud");
    public static final SoundType HANGING_SIGN = named("hanging_sign");
    public static final SoundType NETHER_WOOD_HANGING_SIGN = named("nether_wood_hanging_sign");
    public static final SoundType BAMBOO_WOOD_HANGING_SIGN = named("bamboo_wood_hanging_sign");
    public static final SoundType BAMBOO_WOOD = named("bamboo_wood");
    public static final SoundType NETHER_WOOD = named("nether_wood");
    public static final SoundType CHERRY_WOOD = named("cherry_wood");
    public static final SoundType CHERRY_SAPLING = named("cherry_sapling");
    public static final SoundType CHERRY_LEAVES = named("cherry_leaves");
    public static final SoundType CHERRY_WOOD_HANGING_SIGN = named("cherry_wood_hanging_sign");
    public static final SoundType CHISELED_BOOKSHELF = named("chiseled_bookshelf");
    public static final SoundType SHELF = named("shelf");
    public static final SoundType SUSPICIOUS_SAND = named("suspicious_sand");
    public static final SoundType SUSPICIOUS_GRAVEL = named("suspicious_gravel");
    public static final SoundType DECORATED_POT = named("decorated_pot");
    public static final SoundType DECORATED_POT_CRACKED = named("decorated_pot_cracked");
    public static final SoundType SPONGE = named("sponge");
    public static final SoundType WET_SPONGE = named("wet_sponge");
    public static final SoundType VAULT = named("vault");
    public static final SoundType HEAVY_CORE = named("heavy_core");
    public static final SoundType COBWEB = named("cobweb");
    public static final SoundType IRON = named("iron");
    public static final SoundType POPLAR_LEAVES = named("poplar_leaves");
    public static final SoundType STRAW_BED = named("straw_bed");
    public static final SoundType SHELF_MUSHROOM = named("shelf_mushroom");
    /** Public as the game's access wideners make them (Unified API reads them). */
    public final float volume;
    public final float pitch;
    private final SoundEvent breakSound;
    private final SoundEvent stepSound;
    private final SoundEvent placeSound;
    private final SoundEvent hitSound;
    private final SoundEvent fallSound;

    public SoundType(float volume, float pitch, SoundEvent breakSound, SoundEvent stepSound, SoundEvent placeSound,
            SoundEvent hitSound, SoundEvent fallSound) {
        this.volume = volume;
        this.pitch = pitch;
        this.breakSound = breakSound;
        this.stepSound = stepSound;
        this.placeSound = placeSound;
        this.hitSound = hitSound;
        this.fallSound = fallSound;
    }

    /** One of the game's types by the name its sound ids share: {@code block.<name>.break}, step, place, hit, fall. */
    private static SoundType named(String name) {
        return of(1.0F, 1.0F, "block." + name + ".break", "block." + name + ".step", "block." + name + ".place",
                "block." + name + ".hit", "block." + name + ".fall");
    }

    private static SoundType of(float volume, float pitch, String breakSound, String stepSound, String placeSound,
            String hitSound, String fallSound) {
        return new SoundType(volume, pitch, sound(breakSound), sound(stepSound), sound(placeSound), sound(hitSound),
                sound(fallSound));
    }

    private static SoundEvent sound(String id) {
        return SoundEvent.createVariableRangeEvent(Identifier.withDefaultNamespace(id));
    }

    public float getVolume() {
        return volume;
    }

    public float getPitch() {
        return pitch;
    }

    public SoundEvent getBreakSound() {
        return breakSound;
    }

    public SoundEvent getStepSound() {
        return stepSound;
    }

    public SoundEvent getPlaceSound() {
        return placeSound;
    }

    public SoundEvent getHitSound() {
        return hitSound;
    }

    public SoundEvent getFallSound() {
        return fallSound;
    }
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    public static final net.minecraft.world.level.block.SoundType RESIN_BRICKS = named("resin_bricks");
    public static final net.minecraft.world.level.block.SoundType SULFUR = named("sulfur");
    public static final net.minecraft.world.level.block.SoundType CINNABAR = named("cinnabar");
    // End of what tools/kiln-stubs.py generated.
}
