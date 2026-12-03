package org.lwjgl.sdl;

/**
 * Kiln's stand-in for LWJGL's {@code SDLVideo}: the window's flags as the game's tick said (its focus, D-304); the
 * window itself is Horizon's.
 */
public final class SDLVideo {
    public static final long SDL_WINDOW_OCCLUDED = 0x4L;
    public static final long SDL_WINDOW_HIDDEN = 0x8L;
    public static final long SDL_WINDOW_MINIMIZED = 0x40L;
    public static final long SDL_WINDOW_INPUT_FOCUS = 0x200L;
    public static final long SDL_WINDOW_MOUSE_FOCUS = 0x400L;

    private SDLVideo() {}

    /** The window's flags: focused (with the mouse) or not, as the game said. */
    public static long SDL_GetWindowFlags(long window) {
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
        return mc == null || mc.isWindowActive() ? SDL_WINDOW_INPUT_FOCUS | SDL_WINDOW_MOUSE_FOCUS : 0L;
    }
}
