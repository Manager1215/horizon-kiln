package net.minecraft.client;

/**
 * Kiln's stand-in for {@code GameNarrator}: the screen reader. Horizon's game reads nothing aloud to the mods' screens,
 * so what a mod asks it to say is dropped, and it is never active (Fzzy Config clears it as its screen closes).
 */
public class GameNarrator {
    public static final net.minecraft.network.chat.Component NO_TITLE = net.minecraft.network.chat.CommonComponents.EMPTY;

    public GameNarrator(net.minecraft.client.Minecraft minecraft) {
    }

    protected GameNarrator() {
    }

    public void saySystemChatQueued(net.minecraft.network.chat.Component message) {
    }

    public void saySystemQueued(net.minecraft.network.chat.Component message) {
    }

    public void saySystemNow(net.minecraft.network.chat.Component message) {
    }

    public void saySystemNow(java.lang.String message) {
    }

    public void narrateMessage(java.lang.String message, boolean interrupt) {
    }

    public void logNarratedMessage(java.lang.String message) {
    }

    public boolean isActive() {
        return false;
    }

    public void clear() {
    }
}
