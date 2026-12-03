package net.fabricmc.fabric.api.gamerule.v1;

import net.fabricmc.fabric.api.event.Event;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.gamerules.GameRule;

/**
 * Kiln's stand-in for the Fabric API's {@code GameRuleEvents} (D-270): the event of a rule, made once a rule. Kiln's
 * game rules are Horizon's, which tells Java no change, so the listeners stay quiet.
 */
public class GameRuleEvents {
    protected GameRuleEvents() {}

    public static <T> Event<ValueUpdate<T>> changeCallback(GameRule<T> rule) {
        return kiln.RegistryEvents.quiet(rule);
    }

    public interface ValueUpdate<T> {
        void onGameRuleUpdated(T value, MinecraftServer server);
    }
}
