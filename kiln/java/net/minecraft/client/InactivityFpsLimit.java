package net.minecraft.client;

/** Kiln's stand-in for {@code InactivityFpsLimit}: when the game slows its frames, by the names its options write. */
public enum InactivityFpsLimit implements net.minecraft.util.StringRepresentable {
    MINIMIZED("minimized"),
    AFK("afk");

    private final String name;

    InactivityFpsLimit(String name) {
        this.name = name;
    }

    @Override
    public String getSerializedName() {
        return name;
    }
}
