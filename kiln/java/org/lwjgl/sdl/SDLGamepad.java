package org.lwjgl.sdl;

import java.nio.IntBuffer;

/**
 * Kiln's stand-in for LWJGL's {@code SDLGamepad}: Horizon's window gives Java mods no gamepad, so SDL sees none
 * (MaLiLib asks, D-252).
 */
public final class SDLGamepad {
    private SDLGamepad() {}

    public static boolean SDL_HasGamepad() {
        return false;
    }

    /** No gamepads: null, as SDL's when it has none to list. */
    public static IntBuffer SDL_GetGamepads() {
        return null;
    }

    /** 0: none opened. */
    public static long SDL_OpenGamepad(int instance) {
        return 0L;
    }

    public static void SDL_CloseGamepad(long gamepad) {}

    /** {@code SDL_GAMEPAD_TYPE_UNKNOWN}. */
    public static int SDL_GetGamepadTypeForID(int instance) {
        return 0;
    }

    /** {@code SDL_GAMEPAD_BUTTON_LABEL_UNKNOWN}. */
    public static int SDL_GetGamepadButtonLabel(long gamepad, int button) {
        return 0;
    }
}
