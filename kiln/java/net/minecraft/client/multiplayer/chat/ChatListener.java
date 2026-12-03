package net.minecraft.client.multiplayer.chat;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.network.chat.Component;

/**
 * Kiln's stand-in for {@code ChatListener}: the way a message from the game reaches the chat, for the mods' mixins on
 * it (D-307: Chat Heads finds a message's sender here). Kiln has no signed player message to give it: a player's
 * message comes as the game's text, as a server's system message does.
 */
public class ChatListener {
    private final Minecraft minecraft;

    public ChatListener(Minecraft minecraft) {
        this.minecraft = minecraft;
    }

    protected ChatListener() {
        this(null);
    }

    private ChatComponent chat() {
        Minecraft mc = minecraft != null ? minecraft : Minecraft.getInstance();
        return mc.gui.hud.getChat();
    }

    /** Nothing waits: Kiln's messages come shown. */
    public void flushQueue() {
    }

    /** A player's message without a signature: shown now, as the game's (its lambda is the mods' mixins' target). */
    public void handleDisguisedChatMessage(Component message, net.minecraft.network.chat.ChatType.Bound bound) {
        this.handleMessage(null, () -> {
            chat().addPlayerMessage(message, null, null);
            return true;
        });
    }

    /**
     * A player's signed message, as the game's connection hands it: Kiln has none to hand (a player's message comes as
     * the game's text, D-307); here for the mods' mixins on its way (Chat Heads).
     */
    public void handlePlayerChatMessage(net.minecraft.network.chat.PlayerChatMessage message,
            com.mojang.authlib.GameProfile sender, net.minecraft.network.chat.ChatType.Bound bound) {
        Component decorated = message.decoratedContent();
        java.time.Instant received = java.time.Instant.now();
        this.handleMessage(message.signature(), () -> showMessageToPlayer(bound, message, decorated, sender, false,
                received));
    }

    private boolean showMessageToPlayer(net.minecraft.network.chat.ChatType.Bound bound,
            net.minecraft.network.chat.PlayerChatMessage message, Component decorated,
            com.mojang.authlib.GameProfile sender, boolean onlyShowSecure, java.time.Instant received) {
        chat().addPlayerMessage(decorated, message.signature(), null);
        return true;
    }

    /** Nothing is queued in Kiln: a message is shown at once. */
    private void handleMessage(net.minecraft.network.chat.MessageSignature signature,
            java.util.function.BooleanSupplier show) {
        show.getAsBoolean();
    }

    /** A system message: over the hotbar, or into the chat. */
    public void handleSystemMessage(Component message, boolean overlay) {
        if (overlay) {
            handleOverlay(message);
        } else {
            chat().addServerSystemMessage(message);
        }
    }

    public void handleOverlay(Component message) {
        Minecraft mc = minecraft != null ? minecraft : Minecraft.getInstance();
        mc.gui.hud.setOverlayMessage(message, false);
    }
}
