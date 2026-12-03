package net.minecraft.world.item;

import net.minecraft.util.StringRepresentable;

/** Kiln's stand-in for {@code SwingAnimationType}: how an arm swings with what it holds. */
public enum SwingAnimationType implements StringRepresentable {
    NONE("none"),
    WHACK("whack"),
    STAB("stab");

    public static final StringRepresentable.EnumCodec<SwingAnimationType> CODEC = StringRepresentable.fromEnum(SwingAnimationType::values);
    public static final net.minecraft.network.codec.StreamCodec<io.netty.buffer.ByteBuf, SwingAnimationType> STREAM_CODEC =
            net.minecraft.network.codec.ByteBufCodecs.idMapper(i -> values()[i], Enum::ordinal);

    private final String name;

    SwingAnimationType(String name) {
        this.name = name;
    }

    @Override
    public String getSerializedName() {
        return name;
    }
}
