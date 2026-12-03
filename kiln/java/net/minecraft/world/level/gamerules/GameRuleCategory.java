package net.minecraft.world.level.gamerules;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;

/**
 * Kiln's stand-in for {@code GameRuleCategory}: a group of game rules in the game rules screen, by id. The game's seven,
 * in its order, and the ones mods register ({@code register(Identifier)}, Dasik's library's categories).
 */
public record GameRuleCategory(Identifier id) {
    private static final List<GameRuleCategory> SORT_ORDER = new ArrayList<>();
    public static final GameRuleCategory PLAYER = register("player");
    public static final GameRuleCategory MOBS = register("mobs");
    public static final GameRuleCategory SPAWNING = register("spawning");
    public static final GameRuleCategory DROPS = register("drops");
    public static final GameRuleCategory UPDATES = register("updates");
    public static final GameRuleCategory CHAT = register("chat");
    public static final GameRuleCategory MISC = register("misc");

    public Identifier getDescriptionId() {
        return id;
    }

    private static GameRuleCategory register(String name) {
        return register(Identifier.withDefaultNamespace(name));
    }

    public static GameRuleCategory register(Identifier id) {
        GameRuleCategory category = new GameRuleCategory(id);
        synchronized (SORT_ORDER) {
            if (SORT_ORDER.contains(category)) {
                throw new IllegalArgumentException(
                        String.format(java.util.Locale.ROOT, "Category '%s' is already registered.", id));
            }
            SORT_ORDER.add(category);
        }
        return category;
    }

    public MutableComponent label() {
        return Component.translatable(id.toLanguageKey("gamerule.category"));
    }

    /** Kiln's own: the categories in the screen's order, the game's then the mods'. */
    public static List<GameRuleCategory> kiln$sortOrder() {
        synchronized (SORT_ORDER) {
            return List.copyOf(SORT_ORDER);
        }
    }
}
