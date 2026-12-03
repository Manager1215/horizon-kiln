// Kiln's stand-in (D-282): the game's animations with their ids and serialized names (Shoulder Surfing's config
// writes "bow" and "trident" by default, and a null name stopped it at start).

package net.minecraft.world.item;

public enum ItemUseAnimation implements net.minecraft.util.StringRepresentable {
    NONE(0, "none"), EAT(1, "eat", true), DRINK(2, "drink", true), BLOCK(3, "block"), BOW(4, "bow"),
    TRIDENT(5, "trident"), CROSSBOW(6, "crossbow"), SPYGLASS(7, "spyglass"), TOOT_HORN(8, "toot_horn"),
    BRUSH(9, "brush"), BUNDLE(10, "bundle"), SPEAR(11, "spear", true);

    /** By its serialized name (D-343). */
    public static final com.mojang.serialization.Codec<ItemUseAnimation> CODEC =
            net.minecraft.util.StringRepresentable.fromEnum(ItemUseAnimation::values);

    private final int id;
    private final String name;
    private final boolean customArmTransform;

    ItemUseAnimation(int id, String name) {
        this(id, name, false);
    }

    ItemUseAnimation(int id, String name, boolean customArmTransform) {
        this.id = id;
        this.name = name;
        this.customArmTransform = customArmTransform;
    }

    public int getId() { return id; }

    public java.lang.String getSerializedName() { return name; }

    public boolean hasCustomArmTransform() { return customArmTransform; }
}
