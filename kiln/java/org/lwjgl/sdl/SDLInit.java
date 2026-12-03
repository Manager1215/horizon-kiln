package org.lwjgl.sdl;

/**
 * Kiln's stand-in for LWJGL's {@code SDLInit}: the game's window and input are Horizon's, not SDL's, so a subsystem a
 * mod asks SDL for is never there (MaLiLib's gamepads: it goes on without them, D-252).
 */
public final class SDLInit {
    public static final int SDL_INIT_AUDIO = 0x10;
    public static final int SDL_INIT_VIDEO = 0x20;
    public static final int SDL_INIT_JOYSTICK = 0x200;
    public static final int SDL_INIT_HAPTIC = 0x1000;
    public static final int SDL_INIT_GAMEPAD = 0x2000;
    public static final int SDL_INIT_EVENTS = 0x4000;
    public static final int SDL_INIT_SENSOR = 0x8000;
    public static final int SDL_INIT_CAMERA = 0x10000;

    private SDLInit() {}

    /** False: SDL started nothing. */
    public static boolean SDL_InitSubSystem(int flags) {
        return false;
    }

    /** False: SDL started nothing. */
    public static boolean SDL_Init(int flags) {
        return false;
    }

    /** None of the subsystems runs. */
    public static int SDL_WasInit(int flags) {
        return 0;
    }

    public static void SDL_QuitSubSystem(int flags) {}
}
