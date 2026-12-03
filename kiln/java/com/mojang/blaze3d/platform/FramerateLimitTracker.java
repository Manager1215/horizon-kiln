package com.mojang.blaze3d.platform;

import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;

/**
 * Kiln's stand-in for {@code FramerateLimitTracker}: the frame rate the window is held to. Horizon's frame loop holds
 * its own; Kiln asks this once a tick, and what the mods' mixins in {@link #getFramerateLimit} make it give below the
 * game's own (Dynamic FPS's limit for a window in the background) goes back to Horizon's {@code
 * native_framerate_limit}, which keeps the lower (D-304).
 */
public class FramerateLimitTracker {
    public static final int ICONIFIED_WINDOW_LIMIT = 10;
    public static final int AFK_LIMIT = 30;
    public static final int LONG_AFK_LIMIT = 10;
    public static final long AFK_THRESHOLD_MS = 60000L;
    public static final long LONG_AFK_THRESHOLD_MS = 600000L;
    private static final int OUT_OF_LEVEL_MENU_LIMIT = 60;
    private final Options options;
    private final Minecraft minecraft;
    private int framerateLimit;

    public FramerateLimitTracker(Options options, Minecraft minecraft) {
        this.options = options;
        this.minecraft = minecraft;
        this.framerateLimit = options == null ? 260 : options.framerateLimit().get();
    }

    protected FramerateLimitTracker() {
        this(null, Minecraft.getInstance());
    }

    /** The limit, as vanilla's: the option's, 60 in a menu outside a world. */
    public int getFramerateLimit() {
        if (minecraft.level == null && (minecraft.gui.screen() != null || minecraft.gui.overlay() != null)) {
            return 60;
        }
        return framerateLimit;
    }

    public void setFramerateLimit(int limit) {
        this.framerateLimit = limit;
    }

    public void onInputReceived() {}

    /** Kiln's own: the limit the mods' mixins make it give, or -1 when they leave the game's own (D-304). */
    public int kiln$asked() {
        int own = minecraft.level == null && (minecraft.gui.screen() != null || minecraft.gui.overlay() != null)
                ? OUT_OF_LEVEL_MENU_LIMIT : framerateLimit;
        int asked = getFramerateLimit();
        return asked == own || asked < 1 ? -1 : asked;
    }
}
