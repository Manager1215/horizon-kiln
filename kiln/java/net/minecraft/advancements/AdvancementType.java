package net.minecraft.advancements;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

/** Kiln's stand-in for {@code AdvancementType}: an advancement's frame, as the game names and colours it (D-333). */
public enum AdvancementType implements net.minecraft.util.StringRepresentable {
    TASK("task", ChatFormatting.GREEN),
    CHALLENGE("challenge", ChatFormatting.DARK_PURPLE),
    GOAL("goal", ChatFormatting.GREEN);

    public static final com.mojang.serialization.Codec<net.minecraft.advancements.AdvancementType> CODEC = kiln.Constants.codec("net.minecraft.advancements.AdvancementType.CODEC");

    private final String name;
    private final ChatFormatting color;

    AdvancementType(String name, ChatFormatting color) {
        this.name = name;
        this.color = color;
    }

    public ChatFormatting getChatColor() {
        return color;
    }

    /** The toast's heading for it ({@code advancements.toast.task}, ...). */
    public Component getDisplayName() {
        return Component.translatable("advancements.toast." + name);
    }

    @Override
    public String getSerializedName() {
        return name;
    }

    /** Kiln's own: the frame called {@code name} (the game's {@code advt} line, D-333); a task when unknown. */
    public static AdvancementType kiln$named(String name) {
        for (AdvancementType t : values()) {
            if (t.name.equals(name)) {
                return t;
            }
        }
        return TASK;
    }
}
