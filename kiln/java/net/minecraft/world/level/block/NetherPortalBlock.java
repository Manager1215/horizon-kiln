package net.minecraft.world.level.block;

import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.level.portal.TeleportTransition;

/**
 * Kiln's stand-in for {@code NetherPortalBlock}. Where a trip through it comes out is Horizon's (Rust); its
 * {@code getExitPortal} is called on Kiln's Mixin bridge at horizon-gaps' portal-exit (D-308), for the mods' mixins in
 * it: its search's answer ({@code PortalForcer.findClosestPortalPosition}, Kiln's none) as the mods' mixins leave it is
 * the portal the trip comes out of ({@link #kiln$exit}); none leaves Horizon's own search.
 */
public class NetherPortalBlock extends Block implements Portal {
    public static final net.minecraft.world.level.block.state.properties.EnumProperty<net.minecraft.core.Direction.Axis> AXIS =
            net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_AXIS;

    private static NetherPortalBlock one;
    /** What the last {@code getExitPortal}'s search gave, after the mods' mixins. */
    private BlockPos exit;

    public NetherPortalBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    protected NetherPortalBlock() {
        this(BlockBehaviour.Properties.of()
                .setId(ResourceKey.create(Registries.BLOCK, Identifier.withDefaultNamespace("nether_portal"))));
    }

    /** Kiln's own: the one Kiln calls the bridge's {@code getExitPortal} on (the game's block is Horizon's). */
    public static synchronized NetherPortalBlock kiln$one() {
        if (one == null) {
            one = new NetherPortalBlock();
        }
        return one;
    }

    /** Kiln's own: the exit the last {@code getExitPortal} found, {@code "<x> <y> <z>"}, or empty for Horizon's. */
    public String kiln$exit() {
        return exit == null ? "" : exit.getX() + " " + exit.getY() + " " + exit.getZ();
    }

    @Override
    protected void createBlockStateDefinition(
            net.minecraft.world.level.block.state.StateDefinition.Builder<Block, net.minecraft.world.level.block.state.BlockState> builder) {
        builder.add(AXIS);
    }

    /**
     * The game's: where a trip from {@code entrance} into {@code newLevel} comes out, by the portal closest to
     * {@code approximateExit}. On the bridge only the search runs (its answer, as the mods' mixins leave it, is kept);
     * the transition itself is Horizon's.
     */
    private TeleportTransition getExitPortal(ServerLevel newLevel, Entity entity, BlockPos entrance,
            BlockPos approximateExit, boolean toNether, WorldBorder border) {
        exit = null;
        Optional<BlockPos> found = newLevel.getPortalForcer().findClosestPortalPosition(approximateExit, toNether, border);
        exit = found.orElse(null);
        return kiln.Bridge.body(null, newLevel, entity, entrance, approximateExit, toNether, border);
    }

    public TeleportTransition getPortalDestination(ServerLevel level, Entity entity, BlockPos pos) {
        kiln.Missing.called("net.minecraft.world.level.block.NetherPortalBlock.getPortalDestination");
        return null;
    }
}
