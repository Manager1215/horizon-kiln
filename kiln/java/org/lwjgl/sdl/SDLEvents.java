package org.lwjgl.sdl;

/**
 * Kiln's stand-in for LWJGL's {@code SDLEvents}: the window events Kiln makes from the game's tick (its focus, D-304),
 * polled one at a time as SDL's. SDL's numbers for the types (SDL 3's {@code SDL_events.h}): the mods have them in
 * their own code.
 */
public final class SDLEvents {
    public static final int SDL_EVENT_WINDOW_SHOWN = 0x202;
    public static final int SDL_EVENT_WINDOW_HIDDEN = 0x203;
    public static final int SDL_EVENT_WINDOW_EXPOSED = 0x204;
    public static final int SDL_EVENT_WINDOW_MINIMIZED = 0x209;
    public static final int SDL_EVENT_WINDOW_MAXIMIZED = 0x20A;
    public static final int SDL_EVENT_WINDOW_RESTORED = 0x20B;
    public static final int SDL_EVENT_WINDOW_MOUSE_ENTER = 0x20C;
    public static final int SDL_EVENT_WINDOW_MOUSE_LEAVE = 0x20D;
    public static final int SDL_EVENT_WINDOW_FOCUS_GAINED = 0x20E;
    public static final int SDL_EVENT_WINDOW_FOCUS_LOST = 0x20F;
    public static final int SDL_EVENT_WINDOW_OCCLUDED = 0x216;
    public static final int SDL_EVENT_KEY_DOWN = 0x300;
    public static final int SDL_EVENT_KEY_UP = 0x301;

    /** The events made and not polled yet, by type. */
    private static final java.util.ArrayDeque<Integer> QUEUE = new java.util.ArrayDeque<>();

    private SDLEvents() {}

    /** The next event into {@code event}; false when none waits. */
    public static boolean SDL_PollEvent(SDL_Event event) {
        Integer next;
        synchronized (QUEUE) {
            next = QUEUE.poll();
        }
        if (next == null) {
            return false;
        }
        if (event != null) {
            event.type(next);
        }
        return true;
    }

    /** Kiln's own: an event of {@code type} for the next poll. */
    public static void kiln$push(int type) {
        synchronized (QUEUE) {
            if (QUEUE.size() < 64) {
                QUEUE.add(type);
            }
        }
    }
}
