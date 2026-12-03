package org.lwjgl.sdl;

/**
 * Kiln's stand-in for LWJGL's {@code SDL_KeyboardEvent}: a key's event, as SDL 3 gives it. Kiln makes it of the key
 * Horizon reports (the game's {@code KeyEvent}), for the mods' mixins in {@code SDLEventHandler.handleKeyEvent} (D-350).
 */
public class SDL_KeyboardEvent {
    private int type;
    private int scancode;
    private int key;
    private short mod;
    private boolean down;
    private boolean repeat;

    public SDL_KeyboardEvent() {}

    /** {@code SDLEvents.SDL_EVENT_KEY_DOWN} or {@code SDL_EVENT_KEY_UP}. */
    public int type() {
        return type;
    }

    /** The key's place on the keyboard (SDL's scancode, the game's key code). */
    public int scancode() {
        return scancode;
    }

    /** The key's meaning in the keyboard's layout (SDL's keycode). */
    public int key() {
        return key;
    }

    /** The modifier keys held. */
    public short mod() {
        return mod;
    }

    public boolean down() {
        return down;
    }

    public boolean repeat() {
        return repeat;
    }

    /** Kiln's own: the event's fields. */
    public SDL_KeyboardEvent kiln$set(int type, int scancode, int key, int mod, boolean down, boolean repeat) {
        this.type = type;
        this.scancode = scancode;
        this.key = key;
        this.mod = (short) mod;
        this.down = down;
        this.repeat = repeat;
        return this;
    }
}
