package net.minecraft.world.level;

/**
 * Kiln's stand-in for {@code ClipContext}: a ray between two points and what stops it, as the game's (D-321: a mod's
 * own ray, TSLat's Entity Status picking what is looked at). {@link BlockGetter#clip} walks it.
 */
public class ClipContext {
    public net.minecraft.world.phys.Vec3 from;
    public net.minecraft.world.phys.Vec3 to;
    private final Block block;
    private final Fluid fluid;
    public net.minecraft.world.phys.shapes.CollisionContext collisionContext;

    public ClipContext(net.minecraft.world.phys.Vec3 from, net.minecraft.world.phys.Vec3 to, Block block, Fluid fluid,
            net.minecraft.world.entity.Entity entity) {
        this(from, to, block, fluid, (net.minecraft.world.phys.shapes.CollisionContext) null);
    }

    public ClipContext(net.minecraft.world.phys.Vec3 from, net.minecraft.world.phys.Vec3 to, Block block, Fluid fluid,
            net.minecraft.world.phys.shapes.CollisionContext collisionContext) {
        this.from = from;
        this.to = to;
        this.block = block;
        this.fluid = fluid;
        this.collisionContext = collisionContext;
    }

    protected ClipContext() {
        this(net.minecraft.world.phys.Vec3.ZERO, net.minecraft.world.phys.Vec3.ZERO, Block.COLLIDER, Fluid.NONE,
                (net.minecraft.world.phys.shapes.CollisionContext) null);
    }

    public net.minecraft.world.phys.Vec3 getTo() {
        return to;
    }

    public net.minecraft.world.phys.Vec3 getFrom() {
        return from;
    }

    public net.minecraft.world.phys.shapes.VoxelShape getBlockShape(net.minecraft.world.level.block.state.BlockState state,
            BlockGetter level, net.minecraft.core.BlockPos pos) {
        return block.get(state, level, pos, collisionContext);
    }

    public net.minecraft.world.phys.shapes.VoxelShape getFluidShape(net.minecraft.world.level.material.FluidState state,
            BlockGetter level, net.minecraft.core.BlockPos pos) {
        return fluid.canPick(state) ? net.minecraft.world.phys.shapes.Shapes.block()
                : net.minecraft.world.phys.shapes.Shapes.empty();
    }

    /** Kiln's own: which fluids stop the ray. */
    public Fluid kiln$fluid() {
        return fluid;
    }

    public static enum Block implements ShapeGetter {
        COLLIDER, OUTLINE, VISUAL, FALLDAMAGE_RESETTING;

        public net.minecraft.world.phys.shapes.VoxelShape get(net.minecraft.world.level.block.state.BlockState state,
                BlockGetter level, net.minecraft.core.BlockPos pos, net.minecraft.world.phys.shapes.CollisionContext context) {
            return switch (this) {
                case OUTLINE -> state.getShape(level, pos, context);
                case VISUAL -> state.getVisualShape(level, pos, context);
                default -> state.getCollisionShape(level, pos, context);
            };
        }
    }

    public static enum Fluid {
        NONE, SOURCE_ONLY, ANY, WATER;

        public boolean canPick(net.minecraft.world.level.material.FluidState state) {
            return switch (this) {
                case NONE -> false;
                case SOURCE_ONLY -> state.isSource();
                case ANY -> !state.isEmpty();
                case WATER -> state.is(net.minecraft.world.level.material.Fluids.WATER)
                        || state.is(net.minecraft.world.level.material.Fluids.FLOWING_WATER);
            };
        }
    }

    public static interface ShapeGetter {
        net.minecraft.world.phys.shapes.VoxelShape get(net.minecraft.world.level.block.state.BlockState state,
                BlockGetter level, net.minecraft.core.BlockPos pos, net.minecraft.world.phys.shapes.CollisionContext context);
    }
}
