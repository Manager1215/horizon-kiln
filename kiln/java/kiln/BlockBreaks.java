package kiln;

import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Fabric's block-break events for a player's break (D-291): what the Fabric API's own mixin in {@code
 * ServerPlayerGameMode.destroyBlock} fires, from Kiln's stand-in of it. A player's break reaches it as a row of Kiln's
 * Mixin bridge at Horizon's {@code destroy_block} hook (D-204), which runs when a mod listens to one of these events too
 * ({@link #fires}); a mod's own call of {@code destroyBlock} (a vein miner breaking the rest of the vein) breaks the
 * block as the game does, with the same events.
 */
public final class BlockBreaks {
    private BlockBreaks() {}

    /** Whether a mod listens to an event this class fires: then the bridge's {@code destroy_block} row runs. */
    public static boolean heard() {
        return PlayerBlockBreakEvents.BEFORE.kiln$heard() || PlayerBlockBreakEvents.AFTER.kiln$heard()
                || PlayerBlockBreakEvents.CANCELED.kiln$heard() || AttackBlockCallback.EVENT.kiln$heard();
    }

    /** Whether the bridge's row {@code id} is to run for these events though no mod's mixin goes into its method. */
    static boolean fires(String id) {
        return "destroy_block".equals(id) && heard();
    }

    /**
     * A player's break at Horizon's hook, before Horizon breaks the block: {@code AttackBlockCallback} (Horizon's hook
     * is the break, not its start; a {@code FAIL} keeps the block), then {@code PlayerBlockBreakEvents.BEFORE} (false
     * keeps the block, and {@code CANCELED} hears it) and, when it goes ahead, {@code AFTER} (at once: the block is
     * still there to the mods' code, as the hook comes before the break). Whether the block breaks.
     */
    public static boolean player(ServerPlayer player, ServerLevel level, BlockPos pos) {
        if (player == null || level == null) {
            return true;
        }
        BlockState state = level.getBlockState(pos);
        BlockEntity entity = level.getBlockEntity(pos);
        InteractionResult attack = AttackBlockCallback.EVENT.invoker().interact(player, level, InteractionHand.MAIN_HAND,
                pos, face(player, pos));
        if (attack instanceof InteractionResult.Fail) {
            return false;
        }
        if (!before(player, level, pos, state, entity)) {
            return false;
        }
        PlayerBlockBreakEvents.AFTER.invoker().afterBlockBreak(level, player, pos, state, entity);
        return true;
    }

    /**
     * A mod's own {@code ServerPlayerGameMode.destroyBlock}: the game breaks the block once the call is done ({@code
     * Level.destroyBlock}'s {@code destroy} effect, with its drops unless the player is in creative), between {@code
     * BEFORE} and {@code AFTER} as in the game. False for air, a spectator, or a listener that keeps the block.
     */
    public static boolean byMod(ServerPlayer player, ServerLevel level, BlockPos pos) {
        if (player == null || level == null || player.isSpectator() || !Server.inCall()) {
            return false;
        }
        BlockState state = level.getBlockState(pos);
        if (state.isAir()) {
            return false;
        }
        BlockEntity entity = level.getBlockEntity(pos);
        if (!before(player, level, pos, state, entity)) {
            return false;
        }
        level.destroyBlock(pos, !player.isCreative(), player);
        PlayerBlockBreakEvents.AFTER.invoker().afterBlockBreak(level, player, pos, state, entity);
        return true;
    }

    private static boolean before(ServerPlayer player, ServerLevel level, BlockPos pos, BlockState state,
            BlockEntity entity) {
        if (PlayerBlockBreakEvents.BEFORE.invoker().beforeBlockBreak(level, player, pos, state, entity)) {
            return true;
        }
        PlayerBlockBreakEvents.CANCELED.invoker().onBlockBreakCanceled(level, player, pos, state, entity);
        return false;
    }

    /** The face of the block at {@code pos} the player looks at it from: the one towards their eyes. */
    static Direction face(ServerPlayer player, BlockPos pos) {
        double dx = player.getX() - (pos.getX() + 0.5);
        double dy = player.getY() + 1.62 - (pos.getY() + 0.5);
        double dz = player.getZ() - (pos.getZ() + 0.5);
        return Direction.getNearest(dx, dy, dz);
    }
}
