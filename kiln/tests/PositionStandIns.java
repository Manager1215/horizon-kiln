// What kiln/tests/position_stand_ins.rs checks (D-311): the positions and the client's surroundings Kiln writes by hand
// where they were name-only and answered null (Ambient Sounds' air-pocket scanner, Comfortable Campfires, BET).
// One line per check, "ok <what>" or "WRONG <what>: <got>".
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.Vec3;

public class PositionStandIns {
    static int checks;

    static void check(String what, Object got, Object expected) {
        checks++;
        System.out.println((String.valueOf(got).equals(String.valueOf(expected)) ? "ok " : "WRONG ") + what + ": " + got);
    }

    public static void main(String[] args) {
        // BlockPos.containing(Position): the block a point is in, below zero too.
        check("containing a point", BlockPos.containing(new Vec3(1.5, 64.99, -0.25)), "[1, 64, -1]");
        // The packed forms agree with asLong().
        BlockPos pos = new BlockPos(-30000, -64, 29999);
        long packed = pos.asLong();
        check("packed x, y, z", BlockPos.getX(packed) + " " + BlockPos.getY(packed) + " " + BlockPos.getZ(packed),
                "-30000 -64 29999");
        check("packed as the instance packs", BlockPos.asLong(-30000, -64, 29999) == packed, true);
        check("packed offset", BlockPos.of(BlockPos.offset(packed, 1, 2, -3)), "[-29999, -62, 29996]");
        // Offsets, relative along an axis, rotation.
        BlockPos a = new BlockPos(1, 2, 3);
        check("offset by a vector", a.offset(new Vec3i(1, 1, 1)), "[2, 3, 4]");
        check("subtract", a.subtract(new Vec3i(1, 2, 3)), "[0, 0, 0]");
        check("multiply", a.multiply(2), "[2, 4, 6]");
        check("north 3", a.north(3), "[1, 2, 0]");
        check("relative along y", a.relative(Direction.Axis.Y, -2), "[1, 0, 3]");
        check("at y", a.atY(70), "[1, 70, 3]");
        check("rotated clockwise", a.rotate(Rotation.CLOCKWISE_90), "[-3, 2, 1]");
        check("rotated counter-clockwise", a.rotate(Rotation.COUNTERCLOCKWISE_90), "[3, 2, -1]");
        check("get along an axis", a.get(Direction.Axis.Z), 3);
        check("distance to the middle", a.distToCenterSqr(1.5, 2.5, 3.5), 0.0);
        // A moving position: relative gives a fixed one, the moves move it.
        BlockPos.MutableBlockPos m = a.mutable();
        BlockPos fixed = m.relative(Direction.Axis.X, 1);
        m.move(Direction.UP, 5).move(new Vec3i(1, 0, 0));
        check("mutable moved", m, "[2, 7, 3]");
        check("relative of a mutable stays", fixed + " " + (fixed instanceof BlockPos.MutableBlockPos), "[2, 2, 3] false");
        check("set from packed", m.set(packed), "[-30000, -64, 29999]");
        check("set with offset", m.setWithOffset(a, Direction.SOUTH), "[1, 2, 4]");
        // Positions within steps, nearest first.
        java.util.List<BlockPos> near = new java.util.ArrayList<>();
        BlockPos.withinManhattan(BlockPos.ZERO, 1, 1, 1).forEach(near::add);
        check("within manhattan: 27, the middle first", near.size() + " " + near.get(0), "27 [0, 0, 0]");
        // The player's eyes, for a scanner's origin (Ambient Sounds) and a look (BET).
        LocalPlayer player = new LocalPlayer();
        player.setPos(10.5, 64.0, -3.5);
        Vec3 eyes = player.getEyePosition(0.5F);
        check("eye position", eyes.x + " " + (float) eyes.y + " " + eyes.z, "10.5 65.62 -3.5");
        check("eye y", (float) player.getEyeY(), 65.62F);
        check("block x", player.getBlockX() + " " + player.getBlockY() + " " + player.getBlockZ(), "10 64 -4");
        check("scanner origin", BlockPos.containing(player.getEyePosition(1.0F)), "[10, 65, -4]");
        check("distance to a point", player.distanceToSqr(new Vec3(10.5, 66.0, -3.5)), 4.0);
        check("the window's player is local", player.isLocalPlayer(), true);
        // A section: which states may be in it.
        LevelChunkSection air = LevelChunkSection.kiln$air();
        check("air section may hold air", air.maybeHas(s -> s.isAir()), true);
        check("air section holds nothing else", air.maybeHas(s -> !s.isAir()), false);
        // The client's level: the sun's angle from the time of day, a biome with a value, the same entry twice.
        ClientLevel level = new ClientLevel(null, null, null, null, 0, 0, null, false, 0L, 63);
        level.kiln$state(6000L, 0.0F, 0.0F, -64, 384);
        check("sun at noon", level.environmentAttributes().getValue(EnvironmentAttributes.SUN_ANGLE, new Vec3(0, 64, 0)),
                0.0F);
        level.kiln$state(18000L, 0.0F, 0.0F, -64, 384);
        check("sun at midnight", level.environmentAttributes().getValue(EnvironmentAttributes.SUN_ANGLE, BlockPos.ZERO),
                180.0F);
        var biome = level.getBiome(BlockPos.ZERO);
        check("a biome has a value", biome.value() != null, true);
        check("the same entry twice", biome == level.getBiome(new BlockPos(3, 70, 5)), true);
        check("no rain, none at a place", level.isRainingAt(BlockPos.ZERO), false);
        if (checks != 32) {
            System.out.println("WRONG count of checks: " + checks);
        }
    }
}
