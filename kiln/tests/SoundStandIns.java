import net.minecraft.CrashReport;
import net.minecraft.ReportedException;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The stand-ins Presence Footsteps' step generator reads (D-334), a line each for kiln/tests/sound_stand_ins.rs: a
 * block's vanilla default shapes (a whole block, none for air or a block without collision), the box's axis bounds
 * and moves, and a crash report's exception as the cause of its {@code ReportedException}. It runs as a source file
 * with kiln-runtime.jar and the libraries on the class path.
 */
public class SoundStandIns {
    static Block block(String path, BlockBehaviour.Properties properties) {
        return new Block(properties.setId(ResourceKey.create(Registries.BLOCK,
                Identifier.fromNamespaceAndPath("soundtest", path))));
    }

    public static void main(String[] args) {
        Block solid = block("solid", BlockBehaviour.Properties.of());
        Block ghost = block("ghost", BlockBehaviour.Properties.of().noCollision());
        Block air = Block.kiln$byId("minecraft:air");
        System.out.println("shapes " + solid.defaultBlockState().getCollisionShape(null, BlockPos.ZERO).bounds()
                + " " + ghost.defaultBlockState().getCollisionShape(null, BlockPos.ZERO).isEmpty()
                + " " + ghost.defaultBlockState().getShape(null, BlockPos.ZERO).isEmpty()
                + " " + air.defaultBlockState().getCollisionShape(null, BlockPos.ZERO).isEmpty());
        AABB box = new AABB(0, 1, 2, 3, 4, 5);
        System.out.println("box " + box.min(Direction.Axis.Y) + " " + box.max(Direction.Axis.Z) + " "
                + box.move(new Vec3(1, 1, 1)).minX + " " + box.intersects(2.5, 3.5, 4.5, 9, 9, 9) + " "
                + box.intersects(3, 4, 5, 9, 9, 9) + " " + box.expandTowards(-1, 0, 2) + " " + box.getSize());
        RuntimeException inner = new IllegalStateException("inner");
        ReportedException reported = new ReportedException(CrashReport.forThrowable(inner, "Generating PF sounds"));
        System.out.println("cause " + (reported.getCause() == inner) + " " + reported.getMessage());
    }
}
