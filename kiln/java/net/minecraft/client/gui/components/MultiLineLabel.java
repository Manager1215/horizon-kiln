package net.minecraft.client.gui.components;

import java.util.List;
import net.minecraft.client.gui.ActiveTextCollector;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.TextAlignment;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

/**
 * Kiln's stand-in for {@code MultiLineLabel}: text wrapped to a width, line by line, handed to a collector.
 */
public interface MultiLineLabel {
    MultiLineLabel EMPTY = new MultiLineLabel() {
        @Override
        public int visitLines(TextAlignment alignment, int x, int y, int lineHeight, ActiveTextCollector collector) {
            return y;
        }

        @Override
        public int getLineCount() {
            return 0;
        }

        @Override
        public int getWidth() {
            return 0;
        }
    };

    static MultiLineLabel create(Font font, Component... messages) {
        return create(font, Integer.MAX_VALUE, Integer.MAX_VALUE, messages);
    }

    static MultiLineLabel create(Font font, int maxWidth, Component... messages) {
        return create(font, maxWidth, Integer.MAX_VALUE, messages);
    }

    static MultiLineLabel create(Font font, Component message, int maxWidth) {
        return create(font, maxWidth, Integer.MAX_VALUE, message);
    }

    static MultiLineLabel create(Font font, int maxWidth, int maxRows, Component... messages) {
        if (messages.length == 0) {
            return EMPTY;
        }
        java.util.ArrayList<FormattedCharSequence> lines = new java.util.ArrayList<>();
        for (Component message : messages) {
            lines.addAll(font.split(message, maxWidth));
        }
        List<FormattedCharSequence> shown = lines.size() > maxRows ? lines.subList(0, maxRows) : lines;
        int width = 0;
        for (FormattedCharSequence line : shown) {
            width = Math.max(width, font.width(line));
        }
        int widest = width;
        return new MultiLineLabel() {
            @Override
            public int visitLines(TextAlignment alignment, int x, int y, int lineHeight,
                    ActiveTextCollector collector) {
                int at = y;
                for (FormattedCharSequence line : shown) {
                    collector.accept(alignment, x, at, line);
                    at += lineHeight;
                }
                return at;
            }

            @Override
            public int getLineCount() {
                return shown.size();
            }

            @Override
            public int getWidth() {
                return widest;
            }
        };
    }

    int visitLines(TextAlignment alignment, int x, int y, int lineHeight, ActiveTextCollector collector);

    int getLineCount();

    int getWidth();
}
