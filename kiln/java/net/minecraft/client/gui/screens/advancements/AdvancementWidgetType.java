package net.minecraft.client.gui.screens.advancements;

import net.minecraft.advancements.AdvancementType;
import net.minecraft.resources.Identifier;

/**
 * Kiln's stand-in for {@code AdvancementWidgetType}: an advancement drawn as obtained or not, by the game's GUI sprites
 * of that name ({@code advancements/box_obtained}, {@code advancements/task_frame_unobtained}, ...; D-333).
 */
public enum AdvancementWidgetType {
    OBTAINED("obtained"),
    UNOBTAINED("unobtained");

    private final String state;

    AdvancementWidgetType(String state) {
        this.state = state;
    }

    public Identifier boxSprite() {
        return Identifier.withDefaultNamespace("advancements/box_" + state);
    }

    public Identifier frameSprite(AdvancementType type) {
        return Identifier.withDefaultNamespace("advancements/" + type.getSerializedName() + "_frame_" + state);
    }
}
