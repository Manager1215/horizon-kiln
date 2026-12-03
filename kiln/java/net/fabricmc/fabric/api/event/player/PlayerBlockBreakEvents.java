package net.fabricmc.fabric.api.event.player;

import net.fabricmc.fabric.api.event.Event;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Kiln's stand-in for the Fabric API's {@code PlayerBlockBreakEvents}, fired by kiln.BlockBreaks (D-291). {@code BEFORE}'s
 * invoker is Fabric's: the first listener that says false keeps the block, and the rest aren't asked.
 */
public final class PlayerBlockBreakEvents {
    public static final Event<Before> BEFORE = Event.kiln$of(listeners -> (level, player, pos, state, entity) -> {
        for (Before listener : java.util.List.copyOf(listeners)) {
            if (!listener.beforeBlockBreak(level, player, pos, state, entity)) {
                return false;
            }
        }
        return true;
    });
    public static final Event<After> AFTER = Event.kiln$of(listeners -> (level, player, pos, state, entity) -> {
        for (After listener : java.util.List.copyOf(listeners)) {
            listener.afterBlockBreak(level, player, pos, state, entity);
        }
    });
    public static final Event<Canceled> CANCELED = Event.kiln$of(listeners -> (level, player, pos, state, entity) -> {
        for (Canceled listener : java.util.List.copyOf(listeners)) {
            listener.onBlockBreakCanceled(level, player, pos, state, entity);
        }
    });

    private PlayerBlockBreakEvents() {}

    @FunctionalInterface
    public interface Before {
        boolean beforeBlockBreak(Level level, Player player, BlockPos pos, BlockState state, BlockEntity blockEntity);
    }

    @FunctionalInterface
    public interface After {
        void afterBlockBreak(Level level, Player player, BlockPos pos, BlockState state, BlockEntity blockEntity);
    }

    @FunctionalInterface
    public interface Canceled {
        void onBlockBreakCanceled(Level level, Player player, BlockPos pos, BlockState state, BlockEntity blockEntity);
    }
}
