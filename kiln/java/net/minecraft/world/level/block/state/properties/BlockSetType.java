package net.minecraft.world.level.block.state.properties;

import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.level.block.SoundType;

/**
 * Kiln's stand-in for {@code BlockSetType}: what a family of doors, trapdoors, plates and buttons share (whether a hand
 * opens them, their sounds), as vanilla's record has it. The game's door blocks carry theirs from its prepared
 * resources.
 */
public record BlockSetType(String name, boolean canOpenByHand, boolean canOpenByWindCharge,
        boolean canButtonBeActivatedByArrows, BlockSetType.PressurePlateSensitivity pressurePlateSensitivity,
        SoundType soundType, SoundEvent doorClose, SoundEvent doorOpen, SoundEvent trapdoorClose,
        SoundEvent trapdoorOpen, SoundEvent pressurePlateClickOff, SoundEvent pressurePlateClickOn,
        SoundEvent buttonClickOff, SoundEvent buttonClickOn) {
    public static final BlockSetType IRON = new BlockSetType("iron", false, false, false,
            PressurePlateSensitivity.EVERYTHING, SoundType.IRON, sound("block.iron_door.close"),
            sound("block.iron_door.open"), sound("block.iron_trapdoor.close"), sound("block.iron_trapdoor.open"),
            sound("block.metal_pressure_plate.click_off"), sound("block.metal_pressure_plate.click_on"),
            sound("block.stone_button.click_off"), sound("block.stone_button.click_on"));
    public static final BlockSetType COPPER = new BlockSetType("copper", true, true, false,
            PressurePlateSensitivity.EVERYTHING, SoundType.COPPER, sound("block.copper_door.close"),
            sound("block.copper_door.open"), sound("block.copper_trapdoor.close"), sound("block.copper_trapdoor.open"),
            sound("block.metal_pressure_plate.click_off"), sound("block.metal_pressure_plate.click_on"),
            sound("block.stone_button.click_off"), sound("block.stone_button.click_on"));
    public static final BlockSetType GOLD = new BlockSetType("gold", false, true, false,
            PressurePlateSensitivity.EVERYTHING, SoundType.METAL, sound("block.iron_door.close"),
            sound("block.iron_door.open"), sound("block.iron_trapdoor.close"), sound("block.iron_trapdoor.open"),
            sound("block.metal_pressure_plate.click_off"), sound("block.metal_pressure_plate.click_on"),
            sound("block.stone_button.click_off"), sound("block.stone_button.click_on"));
    public static final BlockSetType STONE = stone("stone");
    public static final BlockSetType POLISHED_BLACKSTONE = stone("polished_blackstone");
    public static final BlockSetType OAK = new BlockSetType("oak");
    public static final BlockSetType SPRUCE = new BlockSetType("spruce");
    public static final BlockSetType BIRCH = new BlockSetType("birch");
    public static final BlockSetType ACACIA = new BlockSetType("acacia");
    public static final BlockSetType JUNGLE = new BlockSetType("jungle");
    public static final BlockSetType DARK_OAK = new BlockSetType("dark_oak");
    public static final BlockSetType PALE_OAK = new BlockSetType("pale_oak");
    public static final BlockSetType MANGROVE = new BlockSetType("mangrove");
    public static final BlockSetType CHERRY = wood("cherry", SoundType.CHERRY_WOOD, "cherry_wood");
    public static final BlockSetType POPLAR = new BlockSetType("poplar");
    public static final BlockSetType CRIMSON = wood("crimson", SoundType.NETHER_WOOD, "nether_wood");
    public static final BlockSetType WARPED = wood("warped", SoundType.NETHER_WOOD, "nether_wood");
    public static final BlockSetType BAMBOO = wood("bamboo", SoundType.BAMBOO_WOOD, "bamboo_wood");

    /** A stone set: what a hand opens, a plate only mobs press, with the iron door's and stone plate's sounds. */
    private static BlockSetType stone(String name) {
        return new BlockSetType(name, true, true, false, PressurePlateSensitivity.MOBS, SoundType.STONE,
                sound("block.iron_door.close"), sound("block.iron_door.open"), sound("block.iron_trapdoor.close"),
                sound("block.iron_trapdoor.open"), sound("block.stone_pressure_plate.click_off"),
                sound("block.stone_pressure_plate.click_on"), sound("block.stone_button.click_off"),
                sound("block.stone_button.click_on"));
    }

    /** A wooden set with its own sounds ({@code block.<sounds>_door.open}). */
    private static BlockSetType wood(String name, SoundType type, String sounds) {
        return new BlockSetType(name, true, true, true, PressurePlateSensitivity.EVERYTHING, type,
                sound("block." + sounds + "_door.close"), sound("block." + sounds + "_door.open"),
                sound("block." + sounds + "_trapdoor.close"), sound("block." + sounds + "_trapdoor.open"),
                sound("block." + sounds + "_pressure_plate.click_off"), sound("block." + sounds + "_pressure_plate.click_on"),
                sound("block." + sounds + "_button.click_off"), sound("block." + sounds + "_button.click_on"));
    }

    /** A wooden set: what a hand opens, with the wooden door's sounds. */
    public BlockSetType(String name) {
        this(name, true, true, true, PressurePlateSensitivity.EVERYTHING, SoundType.WOOD,
                sound("block.wooden_door.close"), sound("block.wooden_door.open"), sound("block.wooden_trapdoor.close"),
                sound("block.wooden_trapdoor.open"), sound("block.wooden_pressure_plate.click_off"),
                sound("block.wooden_pressure_plate.click_on"), sound("block.wooden_button.click_off"),
                sound("block.wooden_button.click_on"));
    }

    private static SoundEvent sound(String id) {
        return SoundEvent.createVariableRangeEvent(Identifier.withDefaultNamespace(id));
    }

    /** Kiln's own: a sound the game's data names ({@code minecraft:block.wooden_door.open}); none for none. */
    public static SoundEvent kiln$sound(String id) {
        return id == null || id.isEmpty() ? null : SoundEvent.createVariableRangeEvent(Identifier.parse(id));
    }

    public static enum PressurePlateSensitivity {
        EVERYTHING,
        MOBS;
    }
    /** The sets by name, as the game's registry has them: the game's own and those mods register. */
    public static final java.util.Map<String, BlockSetType> TYPES = new java.util.LinkedHashMap<>();
    public static final com.mojang.serialization.Codec<BlockSetType> CODEC = com.mojang.serialization.Codec.STRING
            .xmap(TYPES::get, BlockSetType::name);

    static {
        for (BlockSetType type : new BlockSetType[] {IRON, COPPER, GOLD, STONE, POLISHED_BLACKSTONE, OAK, SPRUCE, BIRCH,
                ACACIA, JUNGLE, DARK_OAK, PALE_OAK, MANGROVE, CHERRY, POPLAR, CRIMSON, WARPED, BAMBOO}) {
            register(type);
        }
    }

    public static BlockSetType register(BlockSetType type) {
        TYPES.put(type.name(), type);
        return type;
    }

    public static java.util.stream.Stream<BlockSetType> values() {
        return TYPES.values().stream();
    }
}
