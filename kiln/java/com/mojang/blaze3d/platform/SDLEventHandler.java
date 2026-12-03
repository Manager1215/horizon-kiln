package com.mojang.blaze3d.platform;

import org.lwjgl.sdl.SDLEvents;
import org.lwjgl.sdl.SDL_Event;

/**
 * Kiln's stand-in for {@code SDLEventHandler}: the window's events. Horizon's window has its own; Kiln polls the
 * window events it makes from the game's tick (its focus: {@code Minecraft.kiln$focused}), so the mods' mixins here
 * see them as SDL's (Dynamic FPS's power states, D-304). The input itself reaches the mods through Horizon's hooks.
 */
public class SDLEventHandler {
    public SDLEventHandler() {}

    public SDLEventHandler(net.minecraft.client.Minecraft minecraft, Window window) {}

    /** The events waiting, one at a time, as vanilla's loop. */
    public void pollEvents() {
        SDL_Event event = SDL_Event.malloc();
        while (SDLEvents.SDL_PollEvent(event)) {
            if (event.type() == kiln$MOUSE_BUTTON_DOWN || event.type() == kiln$MOUSE_BUTTON_UP) {
                handleMouseButtonEvent(event);
            }
        }
        event.free();
    }

    /** A mouse button's event: Horizon's input does the rest; this is for the mods' mixins (D-304). */
    private void handleMouseButtonEvent(SDL_Event event) {}

    /** SDL's mouse button events (SDL 3's numbers). */
    private static final int kiln$MOUSE_BUTTON_DOWN = 0x401;
    private static final int kiln$MOUSE_BUTTON_UP = 0x402;

    /**
     * A key's event. As vanilla's, it comes before {@code KeyboardHandler.keyPress}: the mods' mixins at its head see
     * every key (MaLiLib keeps the keys held from them), and one that cancels it keeps the key from {@code keyPress}.
     */
    private void handleKeyEvent(SDL_Event event) {
        kiln$keyRan = true;
    }

    /** Whether {@link #handleKeyEvent}'s own code ran (no mixin cancelled it). */
    private boolean kiln$keyRan;

    /**
     * Kiln's own: the key {@code event} going down ({@code action} 1), repeating (2) or up (0), as SDL's event to
     * {@link #handleKeyEvent} (D-350); false when a mod's mixin cancelled it.
     */
    public boolean kiln$key(net.minecraft.client.input.KeyEvent event, int action) {
        SDL_Event sdl = SDL_Event.malloc();
        int type = action == 0 ? SDLEvents.SDL_EVENT_KEY_UP : SDLEvents.SDL_EVENT_KEY_DOWN;
        sdl.type(type);
        sdl.key().kiln$set(type, event.key(), event.keycode(), event.modifiers(), action != 0, action == 2);
        kiln$keyRan = false;
        handleKeyEvent(sdl);
        return kiln$keyRan;
    }

    /** Kiln's own: the window's focus changed; its events polled now. */
    public void kiln$focus(boolean focused) {
        if (focused) {
            SDLEvents.kiln$push(SDLEvents.SDL_EVENT_WINDOW_MOUSE_ENTER);
            SDLEvents.kiln$push(SDLEvents.SDL_EVENT_WINDOW_FOCUS_GAINED);
        } else {
            SDLEvents.kiln$push(SDLEvents.SDL_EVENT_WINDOW_FOCUS_LOST);
            SDLEvents.kiln$push(SDLEvents.SDL_EVENT_WINDOW_MOUSE_LEAVE);
        }
        pollEvents();
    }
}
