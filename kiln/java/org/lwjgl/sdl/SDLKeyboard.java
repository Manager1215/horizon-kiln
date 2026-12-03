package org.lwjgl.sdl;

import com.mojang.blaze3d.platform.InputConstants;
import java.nio.ByteBuffer;

/**
 * Kiln's stand-in for LWJGL's {@code SDLKeyboard}: the game's window is Horizon's, so a mod that asks SDL which keys are
 * held is answered from the keys Kiln knows held ({@code InputConstants.isKeyDown}, by SDL's scancodes, which are the
 * game's key codes). MaLiLib checks its hotkeys' keys this way (D-350).
 */
public final class SDLKeyboard {
    /** SDL's scancodes go below this. */
    private static final int SCANCODES = 512;

    public static final short SDL_KMOD_NONE = 0x0000;
    public static final short SDL_KMOD_LSHIFT = 0x0001;
    public static final short SDL_KMOD_RSHIFT = 0x0002;
    public static final short SDL_KMOD_LCTRL = 0x0040;
    public static final short SDL_KMOD_RCTRL = 0x0080;
    public static final short SDL_KMOD_LALT = 0x0100;
    public static final short SDL_KMOD_RALT = 0x0200;
    public static final short SDL_KMOD_LGUI = 0x0400;
    public static final short SDL_KMOD_RGUI = 0x0800;
    public static final short SDL_KMOD_SHIFT = SDL_KMOD_LSHIFT | SDL_KMOD_RSHIFT;
    public static final short SDL_KMOD_CTRL = SDL_KMOD_LCTRL | SDL_KMOD_RCTRL;
    public static final short SDL_KMOD_ALT = SDL_KMOD_LALT | SDL_KMOD_RALT;
    public static final short SDL_KMOD_GUI = SDL_KMOD_LGUI | SDL_KMOD_RGUI;

    private SDLKeyboard() {}

    /** One byte per scancode, 1 where the key is held now. */
    public static ByteBuffer SDL_GetKeyboardState() {
        ByteBuffer state = ByteBuffer.allocate(SCANCODES);
        for (int code = 0; code < SCANCODES; code++) {
            if (InputConstants.isKeyDown(code)) {
                state.put(code, (byte) 1);
            }
        }
        return state;
    }

    /** The modifier keys held, as SDL's mask (left and right control, shift, alt and GUI: scancodes 224 to 231). */
    public static short SDL_GetModState() {
        short[] bits = {SDL_KMOD_LCTRL, SDL_KMOD_LSHIFT, SDL_KMOD_LALT, SDL_KMOD_LGUI, SDL_KMOD_RCTRL, SDL_KMOD_RSHIFT,
                SDL_KMOD_RALT, SDL_KMOD_RGUI};
        int mod = 0;
        for (int i = 0; i < bits.length; i++) {
            if (InputConstants.isKeyDown(224 + i)) {
                mod |= bits[i];
            }
        }
        return (short) mod;
    }
}
