package net.minecraft.client.multiplayer.chat;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MessageSignature;
import net.minecraft.util.FormattedCharSequence;

/**
 * Kiln's stand-in for {@code GuiMessage}: a message in Kiln's Java chat ({@code ChatComponent}), which the mods' code
 * reads and changes (D-307). Horizon keeps and draws the chat the player sees.
 */
public record GuiMessage(int addedTime, Component content, MessageSignature signature, GuiMessageSource source,
        GuiMessageTag tag) {

    /** The message's lines at {@code maxWidth}, room left for its tag's icon, as the chat wraps it. */
    public List<FormattedCharSequence> splitLines(Font font, int maxWidth) {
        if (tag != null && tag.icon() != null) {
            maxWidth -= GuiMessageTag.Icon.WIDTH + 4 + 2;
        }
        List<FormattedCharSequence> lines = new ArrayList<>(font.split(content, Math.max(1, maxWidth)));
        if (lines.isEmpty()) {
            lines.add(FormattedCharSequence.EMPTY);
        }
        return lines;
    }

    /** A wrapped line of a message ({@code ChatComponent.trimmedMessages}). */
    public static record Line(GuiMessage parent, FormattedCharSequence content, boolean endOfEntry) {
        public int addedTime() {
            return parent.addedTime();
        }

        /** The message's tag: the bar at the left of the line (a mod's mixin may answer none, D-307). */
        public GuiMessageTag tag() {
            return parent.tag();
        }

        public GuiMessageSource source() {
            return parent.source();
        }

        /** The room the tag's icon takes after the line. */
        public int getTagIconLeft(Font font) {
            return font.width(content) + 4;
        }
    }
}
