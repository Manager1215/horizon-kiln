package net.minecraft.world.level.portal;

import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.border.WorldBorder;

/**
 * Kiln's stand-in for {@code PortalForcer}: a level's search for the Nether portal closest to a position. Horizon's
 * search (and building of a portal) is Rust, run as a trip comes out; what a mod's code asks here gets Kiln's answers
 * only (D-308): the portal block a player went in by, in the level they left, which horizon-gaps' portal-exit named
 * (vanilla's closest portal to that block is that block); nothing else, so at {@code NetherPortalBlock.getExitPortal}'s
 * search Horizon's own answer stands unless a mod's mixin gives another.
 */
public class PortalForcer {
    /** The portal block the last player who left a level through a Nether portal went in by, by the level left. */
    private static final java.util.Map<String, BlockPos> ENTERED = new java.util.HashMap<>();

    private final ServerLevel level;

    public PortalForcer(ServerLevel level) {
        this.level = level;
    }

    protected PortalForcer() {
        this(null);
    }

    /** Kiln's own: a player went from {@code dimension} through the Nether portal block {@code entry} (D-308). */
    public static void kiln$entered(String dimension, BlockPos entry) {
        synchronized (ENTERED) {
            ENTERED.put(dimension, entry.immutable());
        }
    }

    /** The closest portal Kiln knows of at {@code pos}: the one a player went in by when it is that block. */
    public Optional<BlockPos> findClosestPortalPosition(BlockPos pos, boolean toNether, WorldBorder border) {
        if (level == null || pos == null) {
            return Optional.empty();
        }
        BlockPos entered;
        synchronized (ENTERED) {
            entered = ENTERED.get(level.dimension().identifier().toString());
        }
        return entered != null && entered.equals(pos) ? Optional.of(entered) : Optional.empty();
    }
}
