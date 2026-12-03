// Kiln's stand-in (moved out of kiln/java-gen, D-359): the game's rules by their names and defaults (Horizon's own list,
// horizon-client-core's gamerules.rs, has the same); a mod reads the world's value, which Horizon keeps, during a server
// call, else the default. A rule a mod registers has its default.

package net.minecraft.world.level.gamerules;

public class GameRules {
    public static final net.minecraft.world.level.gamerules.GameRule<java.lang.Boolean> ADVANCE_TIME = net.minecraft.world.level.gamerules.KilnGameRules.make("minecraft:advance_time", true);
    public static final net.minecraft.world.level.gamerules.GameRule<java.lang.Boolean> ADVANCE_WEATHER = net.minecraft.world.level.gamerules.KilnGameRules.make("minecraft:advance_weather", true);
    public static final net.minecraft.world.level.gamerules.GameRule<java.lang.Boolean> BLOCK_DROPS = net.minecraft.world.level.gamerules.KilnGameRules.make("minecraft:block_drops", true);
    public static final net.minecraft.world.level.gamerules.GameRule<java.lang.Boolean> BLOCK_EXPLOSION_DROP_DECAY = net.minecraft.world.level.gamerules.KilnGameRules.make("minecraft:block_explosion_drop_decay", true);
    public static final net.minecraft.world.level.gamerules.GameRule<java.lang.Boolean> COMMAND_BLOCK_OUTPUT = net.minecraft.world.level.gamerules.KilnGameRules.make("minecraft:command_block_output", true);
    public static final net.minecraft.world.level.gamerules.GameRule<java.lang.Boolean> DROWNING_DAMAGE = net.minecraft.world.level.gamerules.KilnGameRules.make("minecraft:drowning_damage", true);
    public static final net.minecraft.world.level.gamerules.GameRule<java.lang.Boolean> ENDER_PEARLS_VANISH_ON_DEATH = net.minecraft.world.level.gamerules.KilnGameRules.make("minecraft:ender_pearls_vanish_on_death", true);
    public static final net.minecraft.world.level.gamerules.GameRule<java.lang.Boolean> ENTITY_DROPS = net.minecraft.world.level.gamerules.KilnGameRules.make("minecraft:entity_drops", true);
    public static final net.minecraft.world.level.gamerules.GameRule<java.lang.Boolean> FALL_DAMAGE = net.minecraft.world.level.gamerules.KilnGameRules.make("minecraft:fall_damage", true);
    public static final net.minecraft.world.level.gamerules.GameRule<java.lang.Boolean> FIRE_DAMAGE = net.minecraft.world.level.gamerules.KilnGameRules.make("minecraft:fire_damage", true);
    public static final net.minecraft.world.level.gamerules.GameRule<java.lang.Integer> FIRE_SPREAD_RADIUS_AROUND_PLAYER = net.minecraft.world.level.gamerules.KilnGameRules.make("minecraft:fire_spread_radius_around_player", 128);
    public static final net.minecraft.world.level.gamerules.GameRule<java.lang.Boolean> FREEZE_DAMAGE = net.minecraft.world.level.gamerules.KilnGameRules.make("minecraft:freeze_damage", true);
    public static final net.minecraft.world.level.gamerules.GameRule<java.lang.Boolean> KEEP_INVENTORY = net.minecraft.world.level.gamerules.KilnGameRules.make("minecraft:keep_inventory", false);
    public static final net.minecraft.world.level.gamerules.GameRule<java.lang.Integer> MAX_BLOCK_MODIFICATIONS = net.minecraft.world.level.gamerules.KilnGameRules.make("minecraft:max_block_modifications", 32768);
    public static final net.minecraft.world.level.gamerules.GameRule<java.lang.Integer> MAX_ENTITY_CRAMMING = net.minecraft.world.level.gamerules.KilnGameRules.make("minecraft:max_entity_cramming", 24);
    public static final net.minecraft.world.level.gamerules.GameRule<java.lang.Integer> MAX_SNOW_ACCUMULATION_HEIGHT = net.minecraft.world.level.gamerules.KilnGameRules.make("minecraft:max_snow_accumulation_height", 1);
    public static final net.minecraft.world.level.gamerules.GameRule<java.lang.Boolean> MOB_DROPS = net.minecraft.world.level.gamerules.KilnGameRules.make("minecraft:mob_drops", true);
    public static final net.minecraft.world.level.gamerules.GameRule<java.lang.Boolean> MOB_EXPLOSION_DROP_DECAY = net.minecraft.world.level.gamerules.KilnGameRules.make("minecraft:mob_explosion_drop_decay", true);
    public static final net.minecraft.world.level.gamerules.GameRule<java.lang.Boolean> MOB_GRIEFING = net.minecraft.world.level.gamerules.KilnGameRules.make("minecraft:mob_griefing", true);
    public static final net.minecraft.world.level.gamerules.GameRule<java.lang.Boolean> NATURAL_HEALTH_REGENERATION = net.minecraft.world.level.gamerules.KilnGameRules.make("minecraft:natural_health_regeneration", true);
    public static final net.minecraft.world.level.gamerules.GameRule<java.lang.Integer> PLAYERS_NETHER_PORTAL_CREATIVE_DELAY = net.minecraft.world.level.gamerules.KilnGameRules.make("minecraft:players_nether_portal_creative_delay", 0);
    public static final net.minecraft.world.level.gamerules.GameRule<java.lang.Integer> PLAYERS_NETHER_PORTAL_DEFAULT_DELAY = net.minecraft.world.level.gamerules.KilnGameRules.make("minecraft:players_nether_portal_default_delay", 80);
    public static final net.minecraft.world.level.gamerules.GameRule<java.lang.Integer> PLAYERS_SLEEPING_PERCENTAGE = net.minecraft.world.level.gamerules.KilnGameRules.make("minecraft:players_sleeping_percentage", 100);
    public static final net.minecraft.world.level.gamerules.GameRule<java.lang.Boolean> PVP = net.minecraft.world.level.gamerules.KilnGameRules.make("minecraft:pvp", true);
    public static final net.minecraft.world.level.gamerules.GameRule<java.lang.Boolean> RAIDS = net.minecraft.world.level.gamerules.KilnGameRules.make("minecraft:raids", true);
    public static final net.minecraft.world.level.gamerules.GameRule<java.lang.Integer> RANDOM_TICK_SPEED = net.minecraft.world.level.gamerules.KilnGameRules.make("minecraft:random_tick_speed", 3);
    public static final net.minecraft.world.level.gamerules.GameRule<java.lang.Integer> RESPAWN_RADIUS = net.minecraft.world.level.gamerules.KilnGameRules.make("minecraft:respawn_radius", 10);
    public static final net.minecraft.world.level.gamerules.GameRule<java.lang.Boolean> SHOW_ADVANCEMENT_MESSAGES = net.minecraft.world.level.gamerules.KilnGameRules.make("minecraft:show_advancement_messages", true);
    public static final net.minecraft.world.level.gamerules.GameRule<java.lang.Boolean> SHOW_DEATH_MESSAGES = net.minecraft.world.level.gamerules.KilnGameRules.make("minecraft:show_death_messages", true);
    public static final net.minecraft.world.level.gamerules.GameRule<java.lang.Boolean> SPAWN_MOBS = net.minecraft.world.level.gamerules.KilnGameRules.make("minecraft:spawn_mobs", true);
    public static final net.minecraft.world.level.gamerules.GameRule<java.lang.Boolean> SPAWN_PATROLS = net.minecraft.world.level.gamerules.KilnGameRules.make("minecraft:spawn_patrols", true);
    public static final net.minecraft.world.level.gamerules.GameRule<java.lang.Boolean> SPAWN_PHANTOMS = net.minecraft.world.level.gamerules.KilnGameRules.make("minecraft:spawn_phantoms", true);
    public static final net.minecraft.world.level.gamerules.GameRule<java.lang.Boolean> SPAWN_WANDERING_TRADERS = net.minecraft.world.level.gamerules.KilnGameRules.make("minecraft:spawn_wandering_traders", true);
    public static final net.minecraft.world.level.gamerules.GameRule<java.lang.Boolean> SPAWN_WARDENS = net.minecraft.world.level.gamerules.KilnGameRules.make("minecraft:spawn_wardens", true);
    public static final net.minecraft.world.level.gamerules.GameRule<java.lang.Boolean> SPECTATORS_GENERATE_CHUNKS = net.minecraft.world.level.gamerules.KilnGameRules.make("minecraft:spectators_generate_chunks", true);
    public static final net.minecraft.world.level.gamerules.GameRule<java.lang.Boolean> SPREAD_VINES = net.minecraft.world.level.gamerules.KilnGameRules.make("minecraft:spread_vines", true);
    public static final net.minecraft.world.level.gamerules.GameRule<java.lang.Boolean> TNT_EXPLOSION_DROP_DECAY = net.minecraft.world.level.gamerules.KilnGameRules.make("minecraft:tnt_explosion_drop_decay", false);
    public static final net.minecraft.world.level.gamerules.GameRule<java.lang.Boolean> WATER_SOURCE_CONVERSION = net.minecraft.world.level.gamerules.KilnGameRules.make("minecraft:water_source_conversion", true);
    public GameRules(net.minecraft.world.flag.FeatureFlagSet p0, net.minecraft.world.level.gamerules.GameRuleMap p1) {  }
    public GameRules(net.minecraft.world.flag.FeatureFlagSet p0) {  }
    public GameRules(java.util.List<net.minecraft.world.level.gamerules.GameRule<?>> p0) {  }
    public java.util.stream.Stream<net.minecraft.world.level.gamerules.GameRule<?>> availableRules() { kiln.Missing.called("net.minecraft.world.level.gamerules.GameRules.availableRules"); return null; }
    /** The world's value of the rule (Horizon's, asked during a server call), else its default. */
    @SuppressWarnings("unchecked")
    public <T> T get(net.minecraft.world.level.gamerules.GameRule<T> rule) {
        if (rule == null) {
            return null;
        }
        T value = rule.defaultValue();
        if (rule.kiln$id != null && (value instanceof Boolean || value instanceof Integer) && kiln.Server.inCall()) {
            try {
                // `<as a boolean> <as an integer>`; empty for a rule Horizon doesn't have.
                String[] answer = kiln.Server.ask("gamerule", rule.kiln$id).split(" ");
                if (answer.length == 2) {
                    return (T) (value instanceof Boolean ? (Object) Boolean.valueOf(answer[0])
                            : (Object) Integer.valueOf(answer[1]));
                }
            } catch (RuntimeException e) {
                // The default.
            }
        }
        return value;
    }
    public <T> void set(net.minecraft.world.level.gamerules.GameRule<T> p0, T p1, net.minecraft.server.MinecraftServer p2) { kiln.Missing.called("net.minecraft.world.level.gamerules.GameRules.set"); }
    public net.minecraft.world.level.gamerules.GameRules copy(net.minecraft.world.flag.FeatureFlagSet p0) { kiln.Missing.called("net.minecraft.world.level.gamerules.GameRules.copy"); return this; }
    public void visitGameRuleTypes(net.minecraft.world.level.gamerules.GameRuleTypeVisitor p0) { kiln.Missing.called("net.minecraft.world.level.gamerules.GameRules.visitGameRuleTypes"); }
    public static net.minecraft.world.level.gamerules.GameRule<java.lang.Boolean> registerBoolean(java.lang.String p0, net.minecraft.world.level.gamerules.GameRuleCategory p1, boolean p2) { kiln.Missing.called("net.minecraft.world.level.gamerules.GameRules.registerBoolean"); return null; }
    public static net.minecraft.world.level.gamerules.GameRule<java.lang.Integer> registerInteger(java.lang.String p0, net.minecraft.world.level.gamerules.GameRuleCategory p1, int p2, int p3) { kiln.Missing.called("net.minecraft.world.level.gamerules.GameRules.registerInteger"); return null; }
    public static net.minecraft.world.level.gamerules.GameRule<java.lang.Integer> registerInteger(java.lang.String p0, net.minecraft.world.level.gamerules.GameRuleCategory p1, int p2, int p3, int p4) { kiln.Missing.called("net.minecraft.world.level.gamerules.GameRules.registerInteger"); return null; }
    public static net.minecraft.world.level.gamerules.GameRule<java.lang.Integer> registerInteger(java.lang.String p0, net.minecraft.world.level.gamerules.GameRuleCategory p1, int p2, int p3, int p4, net.minecraft.world.flag.FeatureFlagSet p5) { kiln.Missing.called("net.minecraft.world.level.gamerules.GameRules.registerInteger"); return null; }
    public static <T> net.minecraft.world.level.gamerules.GameRule<T> register(java.lang.String p0, net.minecraft.world.level.gamerules.GameRuleCategory p1, net.minecraft.world.level.gamerules.GameRuleType p2, com.mojang.brigadier.arguments.ArgumentType<T> p3, com.mojang.serialization.Codec<T> p4, T p5, net.minecraft.world.flag.FeatureFlagSet p6, net.minecraft.world.level.gamerules.GameRules.VisitorCaller<T> p7, java.util.function.ToIntFunction<T> p8) { kiln.Missing.called("net.minecraft.world.level.gamerules.GameRules.register"); return null; }
    public <T> java.lang.String getAsString(net.minecraft.world.level.gamerules.GameRule<T> p0) { kiln.Missing.called("net.minecraft.world.level.gamerules.GameRules.getAsString"); return null; }
    protected GameRules() {  }

    /** Kiln's own: the rules as a new world has them. */
    public static GameRules kiln$defaults() {
        return new GameRules();
    }
    public static interface VisitorCaller<T> {
        void call(net.minecraft.world.level.gamerules.GameRuleTypeVisitor p0, net.minecraft.world.level.gamerules.GameRule<T> p1);
    }
}
