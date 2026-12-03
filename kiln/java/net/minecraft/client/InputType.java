package net.minecraft.client;

/** Kiln's stand-in for {@code InputType}: how the player last moved through a screen, the mouse or the keyboard. */
public enum InputType {
    NONE, MOUSE, KEYBOARD_ARROW, KEYBOARD_TAB;

    public boolean isMouse() {
        return this == MOUSE;
    }

    public boolean isKeyboard() {
        return this == KEYBOARD_ARROW || this == KEYBOARD_TAB;
    }
}
