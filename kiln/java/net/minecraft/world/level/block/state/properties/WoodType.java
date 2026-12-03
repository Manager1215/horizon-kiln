package net.minecraft.world.level.block.state.properties;

import com.mojang.serialization.Codec;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Stream;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.level.block.SoundType;

/**
 * Kiln's stand-in for {@code WoodType} (D-343): a wood's name, its set of doors and buttons, its sounds and its fence
 * gate's, as vanilla's record has them. The game's woods are registered by name; mods add theirs (Fabric's
 * WoodTypeBuilder), and the doors they build of one take its set.
 */
public record WoodType(String name, BlockSetType setType, SoundType soundType, SoundType hangingSignSoundType,
        SoundEvent fenceGateClose, SoundEvent fenceGateOpen) {
    public static final Map<String, WoodType> TYPES = new LinkedHashMap<>();
    public static final Codec<WoodType> CODEC = Codec.STRING.xmap(TYPES::get, WoodType::name);
    public static final WoodType OAK = register(new WoodType("oak", BlockSetType.OAK));
    public static final WoodType SPRUCE = register(new WoodType("spruce", BlockSetType.SPRUCE));
    public static final WoodType BIRCH = register(new WoodType("birch", BlockSetType.BIRCH));
    public static final WoodType CHERRY = register(new WoodType("cherry", BlockSetType.CHERRY, SoundType.CHERRY_WOOD,
            SoundType.CHERRY_WOOD_HANGING_SIGN, sound("block.cherry_wood_fence_gate.close"),
            sound("block.cherry_wood_fence_gate.open")));
    public static final WoodType JUNGLE = register(new WoodType("jungle", BlockSetType.JUNGLE));
    public static final WoodType ACACIA = register(new WoodType("acacia", BlockSetType.ACACIA));
    public static final WoodType DARK_OAK = register(new WoodType("dark_oak", BlockSetType.DARK_OAK));
    public static final WoodType PALE_OAK = register(new WoodType("pale_oak", BlockSetType.PALE_OAK));
    public static final WoodType POPLAR = register(new WoodType("poplar", BlockSetType.POPLAR));
    public static final WoodType CRIMSON = register(nether("crimson", BlockSetType.CRIMSON));
    public static final WoodType WARPED = register(nether("warped", BlockSetType.WARPED));
    public static final WoodType MANGROVE = register(new WoodType("mangrove", BlockSetType.MANGROVE));
    public static final WoodType BAMBOO = register(new WoodType("bamboo", BlockSetType.BAMBOO, SoundType.BAMBOO_WOOD,
            SoundType.BAMBOO_WOOD_HANGING_SIGN, sound("block.bamboo_wood_fence_gate.close"),
            sound("block.bamboo_wood_fence_gate.open")));

    /** A wood with the plain wooden sounds. */
    public WoodType(String name, BlockSetType setType) {
        this(name, setType, SoundType.WOOD, SoundType.HANGING_SIGN, sound("block.fence_gate.close"),
                sound("block.fence_gate.open"));
    }

    private static WoodType nether(String name, BlockSetType setType) {
        return new WoodType(name, setType, SoundType.NETHER_WOOD, SoundType.NETHER_WOOD_HANGING_SIGN,
                sound("block.nether_wood_fence_gate.close"), sound("block.nether_wood_fence_gate.open"));
    }

    private static SoundEvent sound(String id) {
        return SoundEvent.createVariableRangeEvent(Identifier.withDefaultNamespace(id));
    }

    public static WoodType register(WoodType type) {
        TYPES.put(type.name(), type);
        return type;
    }

    public static Stream<WoodType> values() {
        return TYPES.values().stream();
    }
}
