package net.minecraft.util;

import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;

/**
 * Kiln's stand-in for {@code StringDecomposer}: a text's characters one by one, each with its style, as the game feeds
 * them to a sink ({@code §} codes change the style; a broken surrogate pair is the replacement character). Chat Heads
 * finds a sender's name in a message this way (D-307).
 */
public class StringDecomposer {
    private static final char REPLACEMENT = '\uFFFD';
    private static final Optional<Object> STOP = Optional.of(Boolean.TRUE);

    public StringDecomposer() {}

    public static boolean feedChar(Style style, FormattedCharSink sink, int index, char c) {
        return Character.isSurrogate(c) ? sink.accept(index, style, REPLACEMENT) : sink.accept(index, style, c);
    }

    public static boolean iterate(String text, Style style, FormattedCharSink sink) {
        int length = text.length();
        for (int i = 0; i < length; i++) {
            char c = text.charAt(i);
            if (Character.isHighSurrogate(c)) {
                if (i + 1 >= length) {
                    return sink.accept(i, style, REPLACEMENT);
                }
                char low = text.charAt(i + 1);
                if (Character.isLowSurrogate(low)) {
                    if (!sink.accept(i, style, Character.toCodePoint(c, low))) {
                        return false;
                    }
                    i++;
                } else if (!sink.accept(i, style, REPLACEMENT)) {
                    return false;
                }
            } else if (!feedChar(style, sink, i, c)) {
                return false;
            }
        }
        return true;
    }

    public static boolean iterateBackwards(String text, Style style, FormattedCharSink sink) {
        for (int i = text.length() - 1; i >= 0; i--) {
            char c = text.charAt(i);
            if (Character.isLowSurrogate(c)) {
                if (i - 1 < 0) {
                    return sink.accept(0, style, REPLACEMENT);
                }
                char high = text.charAt(i - 1);
                if (Character.isHighSurrogate(high)) {
                    if (!sink.accept(--i, style, Character.toCodePoint(high, c))) {
                        return false;
                    }
                } else if (!sink.accept(i, style, REPLACEMENT)) {
                    return false;
                }
            } else if (!feedChar(style, sink, i, c)) {
                return false;
            }
        }
        return true;
    }

    public static boolean iterateFormatted(String text, Style style, FormattedCharSink sink) {
        return iterateFormatted(text, 0, style, style, sink);
    }

    public static boolean iterateFormatted(String text, int offset, Style current, Style reset,
            FormattedCharSink sink) {
        int length = text.length();
        Style style = current;
        for (int i = offset; i < length; i++) {
            char c = text.charAt(i);
            if (c == '\u00A7') {
                if (i + 1 >= length) {
                    break;
                }
                ChatFormatting format = ChatFormatting.getByCode(text.charAt(i + 1));
                if (format != null) {
                    style = format == ChatFormatting.RESET ? reset : style.applyLegacyFormat(format);
                }
                i++;
            } else if (Character.isHighSurrogate(c)) {
                if (i + 1 >= length) {
                    if (!sink.accept(i, style, REPLACEMENT)) {
                        return false;
                    }
                    break;
                }
                char low = text.charAt(i + 1);
                if (Character.isLowSurrogate(low)) {
                    if (!sink.accept(i, style, Character.toCodePoint(c, low))) {
                        return false;
                    }
                    i++;
                } else if (!sink.accept(i, style, REPLACEMENT)) {
                    return false;
                }
            } else if (!feedChar(style, sink, i, c)) {
                return false;
            }
        }
        return true;
    }

    public static boolean iterateFormatted(FormattedText text, Style style, FormattedCharSink sink) {
        return text.visit((s, part) -> iterateFormatted(part, 0, s, s, sink) ? Optional.empty() : STOP, style)
                .isEmpty();
    }

    public static String getPlainText(FormattedText text) {
        StringBuilder out = new StringBuilder();
        iterateFormatted(text, Style.EMPTY, (index, style, codepoint) -> {
            out.appendCodePoint(codepoint);
            return true;
        });
        return out.toString();
    }
}
