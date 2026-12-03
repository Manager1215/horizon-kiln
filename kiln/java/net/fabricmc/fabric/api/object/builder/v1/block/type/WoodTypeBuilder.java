package net.fabricmc.fabric.api.object.builder.v1.block.type;

import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.WoodType;

/**
 * Kiln's stand-in for Fabric's {@code WoodTypeBuilder} (D-343): a mod's own wood, as Fabric builds it: the oak's
 * sounds, or a copy of another wood, named by its id and of the set it is given.
 */
public final class WoodTypeBuilder {
    private SoundType soundType = WoodType.OAK.soundType();
    private SoundType hangingSignSoundType = WoodType.OAK.hangingSignSoundType();
    private SoundEvent fenceGateCloseSound = WoodType.OAK.fenceGateClose();
    private SoundEvent fenceGateOpenSound = WoodType.OAK.fenceGateOpen();

    public WoodTypeBuilder() {
    }

    public WoodTypeBuilder soundType(SoundType type) { soundType = type; return this; }
    public WoodTypeBuilder hangingSignSoundType(SoundType type) { hangingSignSoundType = type; return this; }
    public WoodTypeBuilder fenceGateCloseSound(SoundEvent sound) { fenceGateCloseSound = sound; return this; }
    public WoodTypeBuilder fenceGateOpenSound(SoundEvent sound) { fenceGateOpenSound = sound; return this; }

    public static WoodTypeBuilder copyOf(WoodTypeBuilder builder) {
        WoodTypeBuilder copy = new WoodTypeBuilder();
        copy.soundType = builder.soundType;
        copy.hangingSignSoundType = builder.hangingSignSoundType;
        copy.fenceGateCloseSound = builder.fenceGateCloseSound;
        copy.fenceGateOpenSound = builder.fenceGateOpenSound;
        return copy;
    }

    public static WoodTypeBuilder copyOf(WoodType type) {
        WoodTypeBuilder copy = new WoodTypeBuilder();
        if (type != null) {
            copy.soundType = type.soundType();
            copy.hangingSignSoundType = type.hangingSignSoundType();
            copy.fenceGateCloseSound = type.fenceGateClose();
            copy.fenceGateOpenSound = type.fenceGateOpen();
        }
        return copy;
    }

    /** Builds the wood named {@code id} of {@code setType} and registers it. */
    public WoodType register(Identifier id, BlockSetType setType) {
        return WoodType.register(build(id, setType));
    }

    /** Builds the wood named {@code id} of {@code setType}, unregistered. */
    public WoodType build(Identifier id, BlockSetType setType) {
        return new WoodType(id.toString(), setType, soundType, hangingSignSoundType, fenceGateCloseSound,
                fenceGateOpenSound);
    }
}
