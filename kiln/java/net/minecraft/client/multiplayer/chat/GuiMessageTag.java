package net.minecraft.client.multiplayer.chat;

import net.minecraft.network.chat.Component;

/** Kiln's stand-in for {@code GuiMessageTag}: the bar at the left of a message's lines and its tooltip (D-307). */
public record GuiMessageTag(int indicatorColor, GuiMessageTag.Icon icon, Component text, String logTag) {
    private static final int SYSTEM_INDICATOR_COLOR = 0xD0D0D0;
    private static final int CHAT_NOT_SECURE_INDICATOR_COLOR = 0xD0D0D0;
    private static final int CHAT_MODIFIED_INDICATOR_COLOR = 0x606060;
    private static final int CHAT_ERROR_INDICATOR_COLOR = 0xFF5555;
    private static final GuiMessageTag SYSTEM = new GuiMessageTag(SYSTEM_INDICATOR_COLOR, null, null, "System");
    private static final GuiMessageTag SYSTEM_SINGLE_PLAYER = new GuiMessageTag(SYSTEM_INDICATOR_COLOR, null,
            Component.translatable("chat.tag.system_single_player"), "System");
    private static final GuiMessageTag CHAT_NOT_SECURE = new GuiMessageTag(CHAT_NOT_SECURE_INDICATOR_COLOR, null,
            Component.translatable("chat.tag.not_secure"), "Not Secure");
    private static final GuiMessageTag CHAT_ERROR = new GuiMessageTag(CHAT_ERROR_INDICATOR_COLOR, null,
            Component.translatable("chat.tag.error"), "Chat Error");

    public static GuiMessageTag system() {
        return SYSTEM;
    }

    public static GuiMessageTag systemSinglePlayer() {
        return SYSTEM_SINGLE_PLAYER;
    }

    public static GuiMessageTag chatNotSecure() {
        return CHAT_NOT_SECURE;
    }

    public static GuiMessageTag chatModified(String original) {
        Component text = Component.literal(original).withStyle(net.minecraft.ChatFormatting.GRAY);
        Component tooltip = Component.translatable("chat.tag.modified").append("\n").append(text);
        return new GuiMessageTag(CHAT_MODIFIED_INDICATOR_COLOR, Icon.CHAT_MODIFIED, tooltip, "Modified");
    }

    public static GuiMessageTag chatError() {
        return CHAT_ERROR;
    }

    /** The icon after a modified message's lines. */
    public static enum Icon {
        CHAT_MODIFIED;

        /** The icon's size, as the game's sprite. */
        public static final int WIDTH = 9;
        public static final int HEIGHT = 9;
    }
}
