package net.fabricmc.fabric.api.object.builder.v1.block.type;

import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.properties.BlockSetType;

/**
 * Kiln's stand-in for Fabric's {@code BlockSetTypeBuilder} (D-343): a mod's own set of doors, trapdoors, plates and
 * buttons, as Fabric builds it: a wooden set's defaults, or a copy of another set, named by its id.
 */
public final class BlockSetTypeBuilder {
    private boolean openByHand = true;
    private boolean openByWindCharge = true;
    private boolean buttonActivatedByArrows = true;
    private BlockSetType.PressurePlateSensitivity pressurePlateSensitivity =
            BlockSetType.PressurePlateSensitivity.EVERYTHING;
    private SoundType soundType = SoundType.WOOD;
    private SoundEvent doorCloseSound;
    private SoundEvent doorOpenSound;
    private SoundEvent trapdoorCloseSound;
    private SoundEvent trapdoorOpenSound;
    private SoundEvent pressurePlateClickOffSound;
    private SoundEvent pressurePlateClickOnSound;
    private SoundEvent buttonClickOffSound;
    private SoundEvent buttonClickOnSound;

    public BlockSetTypeBuilder() {
        BlockSetType oak = BlockSetType.OAK;
        doorCloseSound = oak.doorClose();
        doorOpenSound = oak.doorOpen();
        trapdoorCloseSound = oak.trapdoorClose();
        trapdoorOpenSound = oak.trapdoorOpen();
        pressurePlateClickOffSound = oak.pressurePlateClickOff();
        pressurePlateClickOnSound = oak.pressurePlateClickOn();
        buttonClickOffSound = oak.buttonClickOff();
        buttonClickOnSound = oak.buttonClickOn();
    }

    public BlockSetTypeBuilder openableByHand(boolean openable) { openByHand = openable; return this; }
    public BlockSetTypeBuilder openableByWindCharge(boolean openable) { openByWindCharge = openable; return this; }
    public BlockSetTypeBuilder buttonActivatedByArrows(boolean activated) {
        buttonActivatedByArrows = activated;
        return this;
    }
    public BlockSetTypeBuilder pressurePlateSensitivity(BlockSetType.PressurePlateSensitivity sensitivity) {
        pressurePlateSensitivity = sensitivity;
        return this;
    }
    public BlockSetTypeBuilder soundType(SoundType type) { soundType = type; return this; }
    public BlockSetTypeBuilder doorCloseSound(SoundEvent sound) { doorCloseSound = sound; return this; }
    public BlockSetTypeBuilder doorOpenSound(SoundEvent sound) { doorOpenSound = sound; return this; }
    public BlockSetTypeBuilder trapdoorCloseSound(SoundEvent sound) { trapdoorCloseSound = sound; return this; }
    public BlockSetTypeBuilder trapdoorOpenSound(SoundEvent sound) { trapdoorOpenSound = sound; return this; }
    public BlockSetTypeBuilder pressurePlateClickOffSound(SoundEvent sound) { pressurePlateClickOffSound = sound; return this; }
    public BlockSetTypeBuilder pressurePlateClickOnSound(SoundEvent sound) { pressurePlateClickOnSound = sound; return this; }
    public BlockSetTypeBuilder buttonClickOffSound(SoundEvent sound) { buttonClickOffSound = sound; return this; }
    public BlockSetTypeBuilder buttonClickOnSound(SoundEvent sound) { buttonClickOnSound = sound; return this; }

    public static BlockSetTypeBuilder copyOf(BlockSetTypeBuilder builder) {
        BlockSetTypeBuilder copy = new BlockSetTypeBuilder();
        copy.openByHand = builder.openByHand;
        copy.openByWindCharge = builder.openByWindCharge;
        copy.buttonActivatedByArrows = builder.buttonActivatedByArrows;
        copy.pressurePlateSensitivity = builder.pressurePlateSensitivity;
        copy.soundType = builder.soundType;
        copy.doorCloseSound = builder.doorCloseSound;
        copy.doorOpenSound = builder.doorOpenSound;
        copy.trapdoorCloseSound = builder.trapdoorCloseSound;
        copy.trapdoorOpenSound = builder.trapdoorOpenSound;
        copy.pressurePlateClickOffSound = builder.pressurePlateClickOffSound;
        copy.pressurePlateClickOnSound = builder.pressurePlateClickOnSound;
        copy.buttonClickOffSound = builder.buttonClickOffSound;
        copy.buttonClickOnSound = builder.buttonClickOnSound;
        return copy;
    }

    public static BlockSetTypeBuilder copyOf(BlockSetType type) {
        BlockSetTypeBuilder copy = new BlockSetTypeBuilder();
        if (type == null) {
            return copy;
        }
        copy.openByHand = type.canOpenByHand();
        copy.openByWindCharge = type.canOpenByWindCharge();
        copy.buttonActivatedByArrows = type.canButtonBeActivatedByArrows();
        copy.pressurePlateSensitivity = type.pressurePlateSensitivity();
        copy.soundType = type.soundType();
        copy.doorCloseSound = type.doorClose();
        copy.doorOpenSound = type.doorOpen();
        copy.trapdoorCloseSound = type.trapdoorClose();
        copy.trapdoorOpenSound = type.trapdoorOpen();
        copy.pressurePlateClickOffSound = type.pressurePlateClickOff();
        copy.pressurePlateClickOnSound = type.pressurePlateClickOn();
        copy.buttonClickOffSound = type.buttonClickOff();
        copy.buttonClickOnSound = type.buttonClickOn();
        return copy;
    }

    /** Builds the set named {@code id} and registers it. */
    public BlockSetType register(Identifier id) {
        return BlockSetType.register(build(id));
    }

    /** Builds the set named {@code id}, unregistered. */
    public BlockSetType build(Identifier id) {
        return new BlockSetType(id.toString(), openByHand, openByWindCharge, buttonActivatedByArrows,
                pressurePlateSensitivity, soundType, doorCloseSound, doorOpenSound, trapdoorCloseSound,
                trapdoorOpenSound, pressurePlateClickOffSound, pressurePlateClickOnSound, buttonClickOffSound,
                buttonClickOnSound);
    }
}
