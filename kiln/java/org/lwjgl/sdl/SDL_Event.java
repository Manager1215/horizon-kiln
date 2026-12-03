package org.lwjgl.sdl;

/**
 * Kiln's stand-in for LWJGL's {@code SDL_Event}: one of the window's events. The game's window is Horizon's, not SDL's;
 * Kiln makes the window events it knows of (its focus, from the game's tick) for the mods that read SDL's (Dynamic FPS,
 * D-304), and a key's event of each key Horizon reports (D-350).
 */
public class SDL_Event implements AutoCloseable {
    private int type;

    public SDL_Event() {}

    public static SDL_Event malloc() {
        return new SDL_Event();
    }

    public static SDL_Event calloc() {
        return new SDL_Event();
    }

    /** The event's type ({@code SDLEvents.SDL_EVENT_WINDOW_FOCUS_LOST}). */
    public int type() {
        return type;
    }

    public SDL_Event type(int type) {
        this.type = type;
        return this;
    }

    private final SDL_KeyboardEvent key = new SDL_KeyboardEvent();

    /** The key's event, when the type is {@code SDLEvents.SDL_EVENT_KEY_DOWN} or {@code SDL_EVENT_KEY_UP}. */
    public SDL_KeyboardEvent key() {
        return key;
    }

    public void free() {}

    @Override
    public void close() {}
}
