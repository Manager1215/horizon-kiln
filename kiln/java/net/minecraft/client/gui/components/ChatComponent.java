package net.minecraft.client.gui.components;

import java.util.ArrayList;
import java.util.List;
import kiln.Native;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import net.minecraft.client.multiplayer.chat.GuiMessageSource;
import net.minecraft.client.multiplayer.chat.GuiMessageTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MessageSignature;
import net.minecraft.util.ArrayListDeque;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;

/**
 * Kiln's stand-in for {@code ChatComponent}: the window's chat. Horizon keeps and draws the chat the player sees; this
 * one keeps the same messages for the mods' code, shaped as the game's so that their mixins apply (D-106, D-307): a
 * mod's line goes into Horizon's chat, and what the mods change here (how much the chat keeps, the indicator bar, how
 * a new line comes in, a message's content) is read by {@link kiln.ChatLook} and set in Horizon through horizon-gaps
 * {@code chat}.
 */
public class ChatComponent {
    public static final int BOTTOM_MARGIN = 40;
    private final net.minecraft.client.Minecraft minecraft;
    /** The messages, newest first (vanilla's {@code allMessages}): mods read them. */
    private final List<GuiMessage> allMessages = new ArrayList<>();
    /** The wrapped lines, newest first. */
    public List<GuiMessage.Line> trimmedMessages = new ArrayList<>();
    /** The sent messages and commands, oldest first. */
    private final ArrayListDeque<String> recentChat;
    public int chatScrollbarPos;
    private boolean newMessageSinceScroll;

    /** Kiln's own: a message from Horizon's chat is being added ({@link #kiln$received}). */
    private boolean receiving;
    /** Kiln's own: the arrival number in Horizon's chat of the message being received, -1 for none. */
    private long arrival = -1;
    /** Kiln's own: the message being received as Horizon's chat has it, before the mods' code. */
    private Component received;
    /** Kiln's own: an instance {@link kiln.ChatLook} looks at, which sends nothing to Horizon. */
    private boolean quiet;
    /** Kiln's own: the caps the last messages were kept to, as the mods' mixins made them (D-307). */
    private int messageLimit = 100;
    private int lineLimit = 100;
    private int recentLimit = 100;
    /** Kiln's own: the pose's translation when the chat's lines were drawn last, and the newest line's opacity. */
    private float drawnX;
    private float drawnY;
    private float drawnOpacity = -1;

    public ChatComponent(net.minecraft.client.Minecraft minecraft) {
        this.minecraft = minecraft;
        this.recentChat = new ArrayListDeque<>(100);
    }

    public ChatComponent() {
        this(net.minecraft.client.Minecraft.getInstance());
    }

    private int kiln$ticks() {
        return minecraft != null ? minecraft.gui.hud.kiln$ticks() : 0;
    }

    private Font kiln$font() {
        return minecraft != null ? minecraft.font : FONT;
    }

    private static final Font FONT = new Font();

    /**
     * A line in the chat: a mod's goes into Horizon's; the game's own (Kiln's {@link #kiln$received}) is there. The game
     * has no {@code addMessage(Component)}: mods' mixins on "addMessage" find the one below alone (Chat Animation, D-307).
     */
    public void addClientSystemMessage(Component message) {
        addMessage(message, null, GuiMessageSource.SYSTEM_CLIENT, GuiMessageTag.systemSinglePlayer());
    }

    public void addServerSystemMessage(Component message) {
        addMessage(message, null, GuiMessageSource.SYSTEM_SERVER, GuiMessageTag.systemSinglePlayer());
    }

    public void addPlayerMessage(Component message, MessageSignature signature, GuiMessageTag tag) {
        addMessage(message, signature, GuiMessageSource.PLAYER, tag);
    }

    /** The game's own: the message kept, its lines wrapped; then Kiln's: on to Horizon ({@link #kiln$out}). */
    public void addMessage(Component contents, MessageSignature signature, GuiMessageSource source, GuiMessageTag tag) {
        GuiMessage message = new GuiMessage(kiln$ticks(), contents, signature, source, tag);
        this.logChatMessage(message);
        this.addMessageToDisplayQueue(message);
        this.addMessageToQueue(message);
        kiln$out(message);
    }

    /**
     * Kiln's own: where a message added here goes. A mod's line goes into Horizon's chat as the mods' mixins made it;
     * a message Horizon's chat already shows (being received) goes back only when the mods' code changed its content
     * (Chat Heads' head before the sender), named by its arrival number (D-307).
     */
    private void kiln$out(GuiMessage message) {
        if (quiet) {
            return;
        }
        if (!receiving) {
            Native.chat(message.content());
            return;
        }
        boolean changed = message.content() != received;
        // Kiln's own, for the tries: the first received messages, whether the mods' code changed them (D-307).
        if (said < 20) {
            said++;
            net.minecraft.client.multiplayer.ClientPacketListener connection =
                    minecraft != null ? minecraft.getConnection() : null;
            org.slf4j.LoggerFactory.getLogger("kiln").info(
                    "Kiln: received chat message {} {} by the mods' code, {} players listed (D-307): {}", arrival,
                    changed ? "changed" : "unchanged", connection != null ? connection.getOnlinePlayers().size() : -1,
                    received.getString());
        }
        if (changed && arrival >= 0) {
            kiln.ChatLook.replaced(arrival, message.content());
        }
    }

    private int said;

    /** The game logs each message; Horizon logs its own. */
    private void logChatMessage(GuiMessage message) {
    }

    private void addMessageToDisplayQueue(GuiMessage message) {
        int width = Mth.floor(this.getWidth() / this.getScale());
        List<FormattedCharSequence> lines = message.splitLines(kiln$font(), width);
        for (int i = 0; i < lines.size(); i++) {
            if (this.chatScrollbarPos > 0) {
                this.newMessageSinceScroll = true;
                this.scrollChat(1);
            }
            this.trimmedMessages.add(0, new GuiMessage.Line(message, lines.get(i), i == lines.size() - 1));
        }
        int limit = 100;
        this.lineLimit = limit;
        while (this.trimmedMessages.size() > limit) {
            this.trimmedMessages.remove(this.trimmedMessages.size() - 1);
        }
    }

    private void addMessageToQueue(GuiMessage message) {
        this.allMessages.add(0, message);
        int limit = 100;
        this.messageLimit = limit;
        while (this.allMessages.size() > limit) {
            this.allMessages.remove(this.allMessages.size() - 1);
        }
    }

    public ArrayListDeque<String> getRecentChat() {
        return this.recentChat;
    }

    public void addRecentChat(String message) {
        if (!message.equals(this.recentChat.peekLast())) {
            int limit = 100;
            this.recentLimit = limit;
            while (this.recentChat.size() >= limit) {
                this.recentChat.removeFirst();
            }
            this.recentChat.addLast(message);
        }
        // As the game's: a command goes into the command history too (Chat Patches' condition on it, D-354).
        if (message.startsWith("/") && minecraft != null) {
            this.minecraft.commandHistory().addCommand(message);
        }
    }

    /**
     * Kiln's own: a message came to Horizon's chat, its {@code arrival}-th (-1 unknown); it goes through the game's
     * way into the chat ({@code ChatListener.handleSystemMessage}), for the mods' mixins on it (D-106, D-307). What
     * they change of it goes back to Horizon's ({@link #kiln$out}).
     */
    public void kiln$received(Component message, long arrival) {
        receiving = true;
        this.arrival = arrival;
        this.received = message;
        try {
            net.minecraft.client.multiplayer.chat.ChatListener listener =
                    minecraft != null ? minecraft.gui.chatListener() : null;
            if (listener != null) {
                listener.handleSystemMessage(message, false);
            } else {
                addServerSystemMessage(message);
            }
        } finally {
            receiving = false;
            this.arrival = -1;
            this.received = null;
        }
    }

    public void kiln$received(Component message) {
        kiln$received(message, -1);
    }

    /** Kiln's own: this chat sends nothing to Horizon ({@link kiln.ChatLook}'s). */
    public void kiln$quiet() {
        quiet = true;
    }

    /** Kiln's own: the caps the last messages were kept to: messages, lines, sent messages. */
    public int[] kiln$limits() {
        return new int[] {messageLimit, lineLimit, recentLimit};
    }

    /** Kiln's own: the pose's translation the chat's lines were last drawn with, and the newest line's opacity. */
    public float[] kiln$drawn() {
        return new float[] {drawnX, drawnY, drawnOpacity};
    }

    public void resetChatScroll() {
        this.chatScrollbarPos = 0;
        this.newMessageSinceScroll = false;
    }

    public void scrollChat(int dir) {
        this.chatScrollbarPos += dir;
        int max = this.trimmedMessages.size();
        if (this.chatScrollbarPos > max - this.getLinesPerPage()) {
            this.chatScrollbarPos = max - this.getLinesPerPage();
        }
        if (this.chatScrollbarPos <= 0) {
            this.chatScrollbarPos = 0;
            this.newMessageSinceScroll = false;
        }
    }

    /** The game's: the chat's lines wrapped again from its messages (a changed width or scale). */
    public void rescaleChat() {
        this.resetChatScroll();
        this.refreshTrimmedMessages();
    }

    /** The game's: the lines again, each message wrapped as it was added, oldest first. */
    public void refreshTrimmedMessages() {
        this.trimmedMessages.clear();
        for (int i = this.allMessages.size() - 1; i >= 0; i--) {
            this.addMessageToDisplayQueue(this.allMessages.get(i));
        }
    }

    public void clearMessages(boolean history) {
        this.trimmedMessages.clear();
        this.allMessages.clear();
        if (history) {
            this.recentChat.clear();
        }
        this.resetChatScroll();
    }

    public int getWidth() {
        return getWidth(1.0);
    }

    public int getHeight() {
        return getHeight(isChatFocused() ? 1.0 : 70.0 / 160.0);
    }

    public double getScale() {
        return 1.0;
    }

    public static int getWidth(double setting) {
        return Mth.floor(setting * 280.0 + 40.0);
    }

    public static int getHeight(double setting) {
        return Mth.floor(setting * 160.0 + 20.0);
    }

    public int getLineHeight() {
        return 9;
    }

    public int getLinesPerPage() {
        return this.getHeight() / this.getLineHeight();
    }

    public boolean isChatFocused() {
        return minecraft != null && minecraft.gui.screen() instanceof net.minecraft.client.gui.screens.ChatScreen;
    }

    /**
     * The game's: the chat drawn into {@code graphics}. Horizon draws the chat the player sees; Kiln calls this only on
     * {@link kiln.ChatLook}'s chat, to see where the mods' code moves the lines and how opaque it makes them.
     */
    public void extractRenderState(GuiGraphicsExtractor graphics, Font font, int tickCount, int mouseX, int mouseY,
            DisplayMode displayMode, boolean changeCursorOnHover) {
        graphics.pose().pushMatrix();
        this.extractRenderState(new DrawingAccess(graphics), graphics.guiHeight(), tickCount, displayMode);
        graphics.pose().popMatrix();
    }

    private void extractRenderState(ChatGraphicsAccess graphics, int screenHeight, int tickCount,
            DisplayMode displayMode) {
        int total = this.trimmedMessages.size();
        if (total <= 0) {
            return;
        }
        float scale = (float) this.getScale();
        int maxWidth = Mth.ceil(this.getWidth() / scale);
        int chatBottom = Mth.floor((screenHeight - BOTTOM_MARGIN) / scale);
        int entryHeight = this.getLineHeight();
        // Kiln's own: where the mods' code put the chat before the game's own scale.
        graphics.updatePose(pose -> {
            drawnX = pose.m20();
            drawnY = pose.m21();
        });
        drawnOpacity = -1;
        graphics.updatePose(pose -> {
            pose.scale(scale, scale);
            pose.translate(4.0F, 0.0F);
        });
        AlphaCalculator alpha = displayMode.foreground || quiet
                ? AlphaCalculator.FULLY_VISIBLE
                : AlphaCalculator.timeBased(tickCount);
        int width = maxWidth;
        this.forEachLine(alpha, new LineConsumer() {
            @Override
            public void accept(GuiMessage.Line line, int lineIndex, float opacity) {
                int bottom = chatBottom - lineIndex * entryHeight;
                int top = bottom - entryHeight;
                graphics.fill(-4, top, width + 8, bottom, ((int) (opacity * 0.5F * 255.0F)) << 24);
                if (lineIndex == 0) {
                    drawnOpacity = opacity;
                }
                graphics.handleMessage(top + 1, opacity, line.content());
                GuiMessageTag tag = line.tag();
                if (tag != null) {
                    graphics.handleTag(-4, top, -2, bottom, opacity, tag);
                    if (tag.icon() != null) {
                        graphics.handleTagIcon(line.getTagIconLeft(kiln$font()), bottom - 9, false, tag,
                                tag.icon());
                    }
                }
            }
        });
    }

    private int forEachLine(AlphaCalculator alphaCalculator, LineConsumer lineConsumer) {
        int perPage = this.getLinesPerPage();
        int count = 0;
        for (int i = Math.min(this.trimmedMessages.size() - this.chatScrollbarPos, perPage) - 1; i >= 0; i--) {
            int lineIndex = i + this.chatScrollbarPos;
            GuiMessage.Line line = this.trimmedMessages.get(lineIndex);
            float opacity = alphaCalculator.calculate(line);
            if (opacity > 1.0E-5F) {
                count++;
                lineConsumer.accept(line, i, opacity);
            }
        }
        return count;
    }

    /** A line's opacity: by its age (the unfocused chat), or whole. */
    @FunctionalInterface
    public interface AlphaCalculator {
        AlphaCalculator FULLY_VISIBLE = line -> 1.0F;

        static AlphaCalculator timeBased(int tickCount) {
            return line -> {
                double t = 1.0 - (tickCount - line.addedTime()) / 200.0;
                t = Mth.clamp(t * 10.0, 0.0, 1.0);
                return (float) (t * t);
            };
        }

        float calculate(GuiMessage.Line line);
    }

    public static interface LineConsumer {
        void accept(GuiMessage.Line line, int lineIndex, float opacity);
    }

    public static enum DisplayMode {
        BACKGROUND(false, false), FOREGROUND(true, false), FOREGROUND_RESTRICTED(true, true);

        public final boolean foreground;
        public final boolean showRestrictedPrompt;

        DisplayMode(boolean foreground, boolean showRestrictedPrompt) {
            this.foreground = foreground;
            this.showRestrictedPrompt = showRestrictedPrompt;
        }
    }

    /** What chat draws through, line by line (a mod's own drawing of chat implements it). */
    public interface ChatGraphicsAccess {
        void updatePose(java.util.function.Consumer<org.joml.Matrix3x2f> update);

        void fill(int x0, int y0, int x1, int y1, int argb);

        boolean handleMessage(int y, float opacity, net.minecraft.util.FormattedCharSequence message);

        void handleTag(int x0, int y0, int x1, int y1, float opacity,
                net.minecraft.client.multiplayer.chat.GuiMessageTag tag);

        void handleTagIcon(int x, int y, boolean forceVisible, net.minecraft.client.multiplayer.chat.GuiMessageTag tag,
                net.minecraft.client.multiplayer.chat.GuiMessageTag.Icon icon);
    }

    /**
     * The chat's drawing into a canvas: its pose only. Horizon draws the chat the player sees, so the lines, bars and
     * icons draw nothing here; the pose is the canvas's, which the mods' code moves around the lines.
     */
    private static final class DrawingAccess implements ChatGraphicsAccess {
        private final GuiGraphicsExtractor graphics;

        DrawingAccess(GuiGraphicsExtractor graphics) {
            this.graphics = graphics;
        }

        @Override
        public void updatePose(java.util.function.Consumer<org.joml.Matrix3x2f> update) {
            update.accept(graphics.pose());
        }

        @Override
        public void fill(int x0, int y0, int x1, int y1, int argb) {
        }

        @Override
        public boolean handleMessage(int y, float opacity, FormattedCharSequence message) {
            return false;
        }

        @Override
        public void handleTag(int x0, int y0, int x1, int y1, float opacity, GuiMessageTag tag) {
        }

        @Override
        public void handleTagIcon(int x, int y, boolean forceVisible, GuiMessageTag tag, GuiMessageTag.Icon icon) {
        }
    }

    static record DelayedMessageDeletion(net.minecraft.network.chat.MessageSignature signature, int deletableAfter) {
    }

    public static class State {
        public State(java.util.List<net.minecraft.client.multiplayer.chat.GuiMessage> p0, java.util.List<java.lang.String> p1, java.util.List<net.minecraft.client.gui.components.ChatComponent.DelayedMessageDeletion> p2) {  }
        protected State() {  }
    }

    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    public void captureClickableText(net.minecraft.client.gui.ActiveTextCollector p0, int p1, int p2, net.minecraft.client.gui.components.ChatComponent.DisplayMode p3) { kiln.Missing.called("net.minecraft.client.gui.components.ChatComponent.captureClickableText"); }
    public void deleteMessage(net.minecraft.network.chat.MessageSignature p0) { kiln.Missing.called("net.minecraft.client.gui.components.ChatComponent.deleteMessage"); }
    public static enum ChatMethod {
        MESSAGE, COMMAND;
        public java.lang.String prefix() { kiln.Missing.called("net.minecraft.client.gui.components.ChatComponent.ChatMethod.prefix"); return null; }
    }
    public void discardDraft() { kiln.Missing.called("net.minecraft.client.gui.components.ChatComponent.discardDraft"); }
    public void openScreen(net.minecraft.client.gui.components.ChatComponent.ChatMethod p0, net.minecraft.client.gui.screens.ChatScreen.ChatConstructor<?> p1) { kiln.Missing.called("net.minecraft.client.gui.components.ChatComponent.openScreen"); }
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
}
