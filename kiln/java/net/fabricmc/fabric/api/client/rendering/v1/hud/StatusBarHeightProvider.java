package net.fabricmc.fabric.api.client.rendering.v1.hud;

import java.util.function.ToIntFunction;
import net.minecraft.world.entity.player.Player;

/** Kiln's stand-in for Fabric's {@code StatusBarHeightProvider}: how tall a status bar above the hotbar is. */
@FunctionalInterface
public interface StatusBarHeightProvider extends ToIntFunction<Player> {
    int getStatusBarHeight(Player player);

    @Override
    default int applyAsInt(Player player) {
        return getStatusBarHeight(player);
    }
}
