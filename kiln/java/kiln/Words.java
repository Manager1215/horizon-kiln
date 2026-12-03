package kiln;

import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

/**
 * The word rule of the game's text fields, as the mods have vanilla's {@code EditBox.getWordPosition} (D-306): Better
 * Selection stops a word move at more places. The game's fields are Horizon's, and the game never waits on Java, so
 * horizon-gaps' {@code screens} module asks a table per text it meets ({@code sin words <text>}): each position's word
 * to the left and to the right by the mods' rule ({@code words <text> <l0,...> <r0,...>}), and answers its word moves
 * from it once it is there. Whether any mod changed the rule is found once, on a few texts ({@code wordrule 0|1}); with
 * none, nothing more is said or asked.
 */
public final class Words {
    /** Texts the rules part on: words, digits, signs, runs of spaces. */
    private static final String[] PROBES = {"abc_def ghi-jkl", "12.5x  foo.bar/baz", "camelCase snake_case 3,14"};
    private static EditBox box;
    private static Boolean changed;

    private Words() {}

    private static EditBox box() {
        if (box == null) {
            box = new EditBox(net.minecraft.client.Minecraft.getInstance().font, 0, 0, 200, 20, Component.empty());
            box.setMaxLength(Integer.MAX_VALUE);
        }
        return box;
    }

    /** Once, after the mods' mixins are in: whether the mods' rule is vanilla's, said to the game. */
    static void announce() {
        if (changed != null) {
            return;
        }
        try {
            changed = differs(box());
        } catch (RuntimeException | LinkageError e) {
            Native.log("the mods' word rule for text fields threw " + e + "; the game keeps its own");
            changed = false;
        }
        if (changed) {
            Native.log("a mod changed the word rule of text fields: the game's fields take it (D-306)");
        }
        Host.send("wordrule", changed ? "1" : "0");
    }

    /** Whether {@code box}'s word rule (the mods' mixins in it) is another than vanilla's, on a few texts. */
    public static boolean differs(EditBox box) {
        for (String probe : PROBES) {
            box.setMaxLength(Math.max(box.getMaxLength(), probe.length()));
            box.setValue(probe);
            for (int i = 0; i <= probe.length(); i++) {
                if (box.getWordPosition(-1, i, true) != vanilla(probe, -1, i)
                        || box.getWordPosition(1, i, true) != vanilla(probe, 1, i)) {
                    return true;
                }
            }
        }
        return false;
    }

    /** {@code sin words <text>}: the text's table by the mods' rule, for the game. */
    static void table(String text) {
        if (!Boolean.TRUE.equals(changed)) {
            return;
        }
        String[] table;
        try {
            table = tableOf(box(), text);
        } catch (RuntimeException | LinkageError e) {
            Native.log("the mods' word rule threw " + e + " on a text; the game's rule answers it");
            return;
        }
        if (table != null) {
            Host.send("words", text, table[0], table[1]);
        }
    }

    /**
     * {@code text}'s table by {@code box}'s rule: each position's word to the left, then to the right, as {@code
     * l0,l1,...}; null for a text with characters beyond one Java char (the game counts characters: it keeps its rule).
     */
    public static String[] tableOf(EditBox box, String text) {
        if (text.codePointCount(0, text.length()) != text.length()) {
            return null;
        }
        StringBuilder left = new StringBuilder();
        StringBuilder right = new StringBuilder();
        box.setMaxLength(Math.max(box.getMaxLength(), text.length()));
        box.setValue(text);
        for (int i = 0; i <= text.length(); i++) {
            if (i > 0) {
                left.append(',');
                right.append(',');
            }
            left.append(clamp(box.getWordPosition(-1, i, true), text));
            right.append(clamp(box.getWordPosition(1, i, true), text));
        }
        return new String[] {left.toString(), right.toString()};
    }

    private static int clamp(int at, String text) {
        return Math.max(0, Math.min(text.length(), at));
    }

    /** Vanilla's rule, to tell whether a mod changed it. */
    static int vanilla(String value, int count, int from) {
        int at = from;
        if (count > 0) {
            at = value.indexOf(' ', at);
            if (at == -1) {
                return value.length();
            }
            while (at < value.length() && value.charAt(at) == ' ') {
                at++;
            }
            return at;
        }
        while (at > 0 && value.charAt(at - 1) == ' ') {
            at--;
        }
        while (at > 0 && value.charAt(at - 1) != ' ') {
            at--;
        }
        return at;
    }
}
