// What kiln/tests/picks.rs checks (D-321): a ray through boxes, blocks and the client's mobs, as the game's, for a
// mod that picks what the player looks at (TSLat's Entity Status). One line per check, "ok <what>" or "WRONG <what>: <got>".
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public class Picks {
    static int checks;

    static void check(String what, Object got, Object expected) {
        checks++;
        System.out.println((String.valueOf(got).equals(String.valueOf(expected)) ? "ok " : "WRONG ") + what + ": " + got);
    }

    public static void main(String[] args) {
        AABB box = new AABB(1, 0, 0, 2, 1, 1);
        check("a segment enters a box", box.clip(new Vec3(0, 0.5, 0.5), new Vec3(3, 0.5, 0.5)).map(Vec3::toString)
                .orElse("none"), new Vec3(1, 0.5, 0.5));
        check("a segment from inside enters nothing", box.clip(new Vec3(1.5, 0.5, 0.5), new Vec3(3, 0.5, 0.5)).isPresent(),
                false);
        check("a segment beside it misses", box.clip(new Vec3(0, 2, 0.5), new Vec3(3, 2, 0.5)).isPresent(), false);
        check("a box grown towards a vector", new AABB(0, 0, 0, 1, 1, 1).expandTowards(-1, 0, 2),
                new AABB(-1, 0, 0, 1, 1, 3));
        // A block in the way: the first one on the ray, its face towards the ray's start.
        BlockGetter level = new BlockGetter() {
            public BlockEntity getBlockEntity(BlockPos pos) {
                return null;
            }

            public BlockState getBlockState(BlockPos pos) {
                return pos.equals(new BlockPos(3, 0, 0)) ? Blocks.STONE.defaultBlockState() : Blocks.AIR.defaultBlockState();
            }

            public FluidState getFluidState(BlockPos pos) {
                return getBlockState(pos).getFluidState();
            }
        };
        BlockHitResult hit = level.clip(new ClipContext(new Vec3(0.5, 0.5, 0.5), new Vec3(5.5, 0.5, 0.5),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, (net.minecraft.world.entity.Entity) null));
        check("a ray stops at a block", hit.getType() + " " + hit.getBlockPos() + " " + hit.getDirection() + " "
                + hit.getLocation(), "BLOCK [3, 0, 0] west " + new Vec3(3, 0.5, 0.5));
        BlockHitResult miss = level.clip(new ClipContext(new Vec3(0.5, 2.5, 0.5), new Vec3(5.5, 2.5, 0.5),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, (net.minecraft.world.entity.Entity) null));
        check("a ray over it misses at its end", miss.getType() + " " + miss.getLocation(),
                HitResult.Type.MISS + " " + new Vec3(5.5, 2.5, 0.5));
        // The profiler a mixin's injection point calls: there, and inactive.
        net.minecraft.util.profiling.ProfilerFiller profiler = net.minecraft.util.profiling.Profiler.get();
        profiler.push("pick");
        profiler.pop();
        check("the profiler is the inactive one", profiler == net.minecraft.util.profiling.InactiveProfiler.INSTANCE, true);
        // The client's mobs with their health, and the one a segment meets.
        ClientLevel client = new ClientLevel(null, null, null, null, 0, 0, null, false, 0L, 63);
        client.kiln$mobs("7 minecraft%3Acow 3 0 0.5 8 10");
        net.minecraft.world.entity.Entity cow = client.getEntity(7);
        check("a client mob's health", cow instanceof LivingEntity l ? l.getHealth() + "/" + l.getMaxHealth() : cow, "8.0/10.0");
        check("a living mob is pickable", cow != null && cow.isPickable(), true);
        net.minecraft.world.phys.EntityHitResult met = net.minecraft.world.entity.projectile.ProjectileUtil.getEntityHitResult(
                client, null, new Vec3(0.5, 0.7, 0.5), new Vec3(6, 0.7, 0.5), new AABB(0, -1, -1, 6, 2, 2), e -> true, 0.0F);
        check("the mob a segment meets", met == null ? "none" : met.getEntity().getId() + " " + (float) met.getLocation().x,
                "7 " + (float) (3 - cow.getBbWidth() / 2));
        // A value through its codec and back, as a mod's payload goes to the client (Carry On's carried block).
        net.minecraft.network.codec.StreamCodec<io.netty.buffer.ByteBuf, java.util.List<Integer>> ints =
                net.minecraft.network.codec.ByteBufCodecs.fromCodec(com.mojang.serialization.Codec.INT.listOf());
        io.netty.buffer.ByteBuf buffer = io.netty.buffer.Unpooled.buffer();
        ints.encode(buffer, java.util.List.of(3, 1, 4));
        check("a value round-trips through its codec", ints.decode(buffer), "[3, 1, 4]");
        // The renderer's main camera: there, at the world's origin out of a world.
        check("the main camera out of a world", net.minecraft.client.Minecraft.getInstance().gameRenderer.mainCamera().position(),
                Vec3.ZERO);
        // The looked-at mob with what rides it, and where a carried block may be put down (Carry On).
        check("a mob with what rides it", cow.getPassengersAndSelf().count() + " " + cow.getVehicle(), "1 null");
        check("air is replaced by a block put there", Blocks.AIR.defaultBlockState().canBeReplaced(), true);
        check("stone is not", Blocks.STONE.defaultBlockState().canBeReplaced(), false);
        check("a mob's armour through its attribute map", ((LivingEntity) cow).getAttributes().hasAttribute(
                net.minecraft.world.entity.ai.attributes.Attributes.ARMOR) + " " + ((LivingEntity) cow).getAttributes()
                .getValue(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR), "true 0.0");
        // A HUD's mob icon (TSLat): a render state from Kiln's dispatcher, drawn as nothing.
        net.minecraft.client.renderer.entity.state.EntityRenderState state = net.minecraft.client.Minecraft.getInstance()
                .getEntityRenderDispatcher().getRenderer(cow).createRenderState(cow, 1.0F);
        check("a mob's render state", (state instanceof net.minecraft.client.renderer.entity.state.LivingEntityRenderState)
                + " " + state.boundingBoxHeight + " " + state.shadowPieces.size(), "true " + cow.getBbHeight() + " 0");
        // A client tick of the mobs (D-321: TSLat's state is updated in it): the mob ticks before the game's move, so
        // its old position is where it was.
        client.kiln$mobs("7 minecraft%3Acow 4 0 0.5 8 10");
        check("a client mob ticked, then moved", cow.tickCount + " " + cow.xo + " " + cow.getX(), "1 3.0 4.0");
        if (checks != 18) {
            System.out.println("WRONG count of checks: " + checks);
        }
    }
}
