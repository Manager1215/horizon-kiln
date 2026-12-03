package net.minecraft.world.level.gamerules;

/**
 * Kiln's own: makes a {@link GameRule} for Fabric's {@code GameRuleBuilder} (D-272), which is in another package than
 * the stand-in's constructor. A rule a mod registers has its default value, so the mod's own reads of it go on.
 */
public final class KilnGameRules {
    private KilnGameRules() {}

    public static <T> GameRule<T> make(T defaultValue) {
        GameRule<T> rule = new GameRule<>();
        rule.defaultValue = defaultValue;
        return rule;
    }

    /** One of the game's rules, by its name ({@code minecraft:keep_inventory}), whose world value Horizon keeps. */
    public static <T> GameRule<T> make(String id, T defaultValue) {
        GameRule<T> rule = make(defaultValue);
        rule.kiln$id = id;
        return rule;
    }
}
