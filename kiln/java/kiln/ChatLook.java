package kiln;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import net.minecraft.client.multiplayer.chat.GuiMessageSource;
import net.minecraft.client.multiplayer.chat.GuiMessageTag;
import net.minecraft.network.chat.Component;

/**
 * What the mods' code changes of the chat, for Horizon's (D-307, horizon-gaps {@code chat}). Horizon keeps and draws
 * the chat the player sees; Kiln's {@code ChatComponent} is shaped as the game's, so the mods' mixins apply to it, and
 * this looks at a quiet one (it sends nothing to Horizon) from time to time:
 *
 * <ul>
 *   <li>{@code chat_history} {@code "<messages> <lines>"} and {@code chat_recent} {@code "<sent>"}: the caps the chat
 *       kept a message to (the game's literal 100s, which More Chat History makes 16384);
 *   <li>{@code chat_indicator}: {@code 1} when a line's {@code tag()} answers none though its message has one (Chat
 *       Animation's "remove message indicator"), else {@code -} (the game's setting);
 *   <li>{@code chat_intro} {@code "<ms>:<dx>:<dy>:<opacity>,..."}: how a new line comes in, sampled by drawing the chat
 *       with its line's and the chat's times set back by each age (every {@code long} field the mods' mixins keep on
 *       the chat and its lines: Chat Animation's last message time and line time), against the line long settled;
 *       empty when nothing changes with the age.
 * </ul>
 *
 * A value goes to Horizon (through {@link Back#act}) when it changed. And {@link #replaced}: a message Horizon's chat
 * shows whose content the mods' code changed as it joined the chat here ({@code chat_replace}).
 */
public final class ChatLook {
    /** The client ticks between two looks: the mods' settings can change in their config screens. */
    static final int EVERY = 200;
    /** The ages (milliseconds) an intro is sampled at; the last is the settled line. */
    static final long[] AGES = {0, 10, 20, 30, 40, 50, 60, 70, 80, 90, 100, 120, 140, 160, 180, 200, 250, 300, 400,
            500, 750, 1000, 60_000};
    /** Horizon's own, before anything was sent. */
    private static final Map<String, String> GAMES = Map.of("chat_history", "100 100", "chat_recent", "100",
            "chat_indicator", "-", "chat_intro", "");

    private static final Map<String, String> SENT = new HashMap<>();
    private static int ticks;
    private static boolean failed;

    private ChatLook() {}

    /** At the end of a client tick in a world: a look now and then. */
    static void tick(Minecraft mc) {
        if (failed || ticks++ % EVERY != 0) {
            return;
        }
        try {
            look(mc).forEach(ChatLook::put);
        } catch (Throwable e) {
            // A mod's mixin that breaks on Kiln's chat: Horizon's stays as it is, and Kiln stops looking.
            failed = true;
            System.err.println("[Kiln] The chat's look failed, Horizon's chat stays its own: " + e);
        }
    }

    /** What the mods' code makes of a quiet chat, by key (the class comment). */
    static Map<String, String> look(Minecraft mc) throws ReflectiveOperationException {
        Map<String, String> look = new HashMap<>();
        ChatComponent chat = new ChatComponent(mc);
        chat.kiln$quiet();
        chat.addMessage(Component.literal("Kiln"), null, GuiMessageSource.SYSTEM_SERVER, GuiMessageTag.system());
        int[] limits = chat.kiln$limits();
        look.put("chat_history", limits[0] + " " + limits[1]);
        // A sent message only on the first look: a mod may keep what is sent (a history of its own).
        if (!SENT.containsKey("chat_recent")) {
            chat.addRecentChat("Kiln");
            look.put("chat_recent", Integer.toString(chat.kiln$limits()[2]));
        }
        GuiMessage.Line line = chat.trimmedMessages.isEmpty() ? null : chat.trimmedMessages.get(0);
        boolean hidden = line != null && line.parent().tag() != null && line.tag() == null;
        look.put("chat_indicator", hidden ? "1" : "-");
        look.put("chat_intro", intro(chat, mc));
        return look;
    }

    /** The intro (the class comment); empty for none. */
    static String intro(ChatComponent chat, Minecraft mc) throws ReflectiveOperationException {
        GuiGraphicsExtractor graphics = new GuiGraphicsExtractor(320, 240);
        net.minecraft.client.gui.Font font = mc != null ? mc.font : new net.minecraft.client.gui.Font();
        int tick = mc != null ? mc.gui.hud.kiln$ticks() : 0;
        float[][] drawn = new float[AGES.length][];
        for (int i = 0; i < AGES.length; i++) {
            stamp(chat, System.currentTimeMillis() - AGES[i]);
            chat.extractRenderState(graphics, font, tick, 0, 0, ChatComponent.DisplayMode.BACKGROUND, false);
            drawn[i] = chat.kiln$drawn();
        }
        float[] settled = drawn[AGES.length - 1];
        if (settled[2] <= 0) {
            return "";
        }
        StringBuilder points = new StringBuilder();
        boolean moves = false;
        for (int i = 0; i < AGES.length; i++) {
            float dx = drawn[i][0] - settled[0];
            float dy = drawn[i][1] - settled[1];
            float opacity = Math.max(0, drawn[i][2]) / settled[2];
            moves |= Math.abs(dx) > 1.0e-3 || Math.abs(dy) > 1.0e-3 || Math.abs(opacity - 1) > 1.0e-3;
            if (i > 0) {
                points.append(',');
            }
            points.append(String.format(Locale.ROOT, "%d:%.3f:%.3f:%.4f", AGES[i], dx, dy, opacity));
        }
        return moves ? points.toString() : "";
    }

    /**
     * Every {@code long} field the mods' mixins keep on the chat and its lines (Kiln's stand-ins have none) set to
     * {@code time}: the time a mod's code reads their age from.
     */
    private static void stamp(ChatComponent chat, long time) throws ReflectiveOperationException {
        set(chat, ChatComponent.class, time);
        for (GuiMessage.Line line : chat.trimmedMessages) {
            set(line, GuiMessage.Line.class, time);
        }
    }

    private static void set(Object target, Class<?> type, long time) throws ReflectiveOperationException {
        for (Field field : type.getDeclaredFields()) {
            int modifiers = field.getModifiers();
            if (field.getType() == long.class && !Modifier.isStatic(modifiers) && !Modifier.isFinal(modifiers)) {
                field.setAccessible(true);
                field.setLong(target, time);
            }
        }
    }

    private static void put(String key, String value) {
        String before = SENT.getOrDefault(key, GAMES.get(key));
        SENT.put(key, value);
        if (!value.equals(before)) {
            Back.act(key, value);
        }
    }

    /**
     * A message Horizon's chat shows, its {@code arrival}-th, whose content the mods' code changed as it joined the
     * chat here: back to Horizon's, as the game's JSON.
     */
    public static void replaced(long arrival, Component content) {
        Back.act("chat_replace", arrival + "\u001f" + content.kiln$json());
    }
}
