// What kiln/tests/tick_stand_ins.rs checks (D-296): the stand-ins the server tick family's mods go into, as Kiln writes
// them by hand: Mob's persistence and despawn (Let Me Despawn), Level's tick guard (Neruina); and NetherPortalFix's
// (D-308): a player's mixin fields kept across calls, ServerPlayer.teleport, the portal search and getExitPortal.
// One line per check, "ok <what>" or "WRONG <what>: <got>".
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;

public class TickStandIns {
    static void check(String what, Object got, Object expected) {
        System.out.println((String.valueOf(got).equals(String.valueOf(expected)) ? "ok " : "WRONG ") + what + ": " + got);
    }

    /** A mob whose despawn check goes out the way {@code despawn} says, counting its discards. */
    static final class Counted extends Mob {
        int discards;

        Counted(int despawn, boolean persistent) {
            kiln$despawn = despawn;
            kiln$persistent(persistent);
        }

        @Override
        public void discard() {
            discards++;
        }
    }

    static int despawned(int way, boolean persistent) {
        Counted mob = new Counted(way, persistent);
        mob.checkDespawn();
        return mob.discards;
    }

    public static void main(String[] args) {
        // Let Me Despawn reads the flag before and after a pickup, and clears it through its accessor.
        Counted mob = new Counted(0, false);
        check("a new mob isn't persistent", mob.isPersistenceRequired(), false);
        mob.setPersistenceRequired();
        check("setPersistenceRequired", mob.isPersistenceRequired() + " " + mob.kiln$persistent(), "true true");
        mob.kiln$persistent(false);
        check("a mod's own equipItemIfPossible does nothing", mob.equipItemIfPossible(null, ItemStack.EMPTY).isEmpty()
                + " " + mob.isPersistenceRequired(), "true false");
        mob.setItemSlotAndDropWhenKilled(EquipmentSlot.HEAD, ItemStack.EMPTY);
        check("setItemSlotAndDropWhenKilled makes it persistent", mob.isPersistenceRequired(), true);
        // Its despawn: Horizon's alone (none here), else the three ways out its mixins name by ordinal.
        check("no despawn unless a row says", despawned(0, false), 0);
        check("the peaceful way out", despawned(1, true), 1);
        check("too far, not persistent", despawned(2, false), 1);
        check("too far, persistent", despawned(2, true), 0);
        check("idle, not persistent", despawned(3, false), 1);
        // Neruina wraps the consumer's call in guardEntityTick: the tick runs inside it, and what it throws goes on.
        ServerLevel level = new ServerLevel("minecraft:overworld", 0, null);
        List<Object> ticked = new ArrayList<>();
        level.guardEntityTick(ticked::add, mob);
        check("guardEntityTick runs the tick", ticked.size() == 1 && ticked.get(0) == mob, true);
        String thrown = "nothing";
        try {
            level.guardEntityTick(e -> {
                throw new IllegalStateException("a mod's tick");
            }, mob);
        } catch (IllegalStateException e) {
            thrown = e.getMessage();
        }
        check("what a tick throws goes on", thrown, "a mod's tick");
        check("shouldTickDeath", level.shouldTickDeath(mob), true);
        portals(level);
    }

    /** NetherPortalFix (D-308). */
    static void portals(ServerLevel overworld) {
        // A field a mixin merged into the player (here one Kiln has, named as Mixin's would be) goes from the last
        // stand-in of the same player to the next; another player's, or one after another world opened, starts anew.
        kiln.MixinFields.added("net.minecraft.server.level.ServerPlayer", List.of("wonGame"));
        UUID id = new UUID(1, 2);
        ServerPlayer first = new ServerPlayer(id, "a", overworld, 0, 64, 0, 0, 20);
        first.wonGame = true;
        ServerPlayer next = new ServerPlayer(id, "a", overworld, 0, 64, 0, 0, 20);
        ServerPlayer other = new ServerPlayer(new UUID(3, 4), "b", overworld, 0, 64, 0, 0, 20);
        kiln.MixinFields.forget();
        ServerPlayer later = new ServerPlayer(id, "a", overworld, 0, 64, 0, 0, 20);
        check("a mixin's field kept across calls", next.wonGame + " " + other.wonGame + " " + later.wonGame,
                "true false false");
        // Back where they left, through the portal block they went in by; teleport brings them where Horizon did.
        ServerLevel nether = new ServerLevel("minecraft:the_nether", 0, null);
        BlockPos entry = new BlockPos(1, 201, 0);
        ServerPlayer p = new ServerPlayer(id, "a", nether, 3.5, 70, 4.5, 0, 20);
        p.kiln$departed(overworld, entry);
        check("departed", p.level().dimension().identifier() + " " + p.blockPosition(), "minecraft:overworld " + entry);
        p.teleport(new net.minecraft.world.level.portal.TeleportTransition(nether,
                new net.minecraft.world.phys.Vec3(3.5, 70, 4.5), net.minecraft.world.phys.Vec3.ZERO, 0, 0,
                java.util.Set.of(), null));
        check("teleport", p.level().dimension().identifier() + " " + p.blockPosition(),
                "minecraft:the_nether " + new BlockPos(3, 70, 4));
        // The portal search knows the block a player went in by (departed), in the level they left, and nothing else.
        check("the portal gone in by", overworld.getPortalForcer().findClosestPortalPosition(entry, false, null)
                .map(BlockPos::toString).orElse("none") + " " + nether.getPortalForcer()
                .findClosestPortalPosition(entry, true, null).isPresent() + " " + overworld.getPortalForcer()
                .findClosestPortalPosition(entry.above(), false, null).isPresent(), entry + " false false");
        // getExitPortal's search finds nothing on the bridge: Horizon's exit stands.
        String exit;
        try {
            var block = net.minecraft.world.level.block.NetherPortalBlock.kiln$one();
            var m = block.getClass().getDeclaredMethod("getExitPortal", ServerLevel.class,
                    net.minecraft.world.entity.Entity.class, BlockPos.class, BlockPos.class, boolean.class,
                    net.minecraft.world.level.border.WorldBorder.class);
            m.setAccessible(true);
            m.invoke(block, overworld, p, entry, new BlockPos(24, 70, 32), false,
                    net.minecraft.world.level.border.WorldBorder.KILN$OPEN);
            exit = "[" + block.kiln$exit() + "]";
        } catch (ReflectiveOperationException e) {
            exit = String.valueOf(e);
        }
        check("getExitPortal without a mod", exit, "[]");
        // Lithium's tick scheduler (D-349): a saved tick's delay to a game time and back.
        var saved = new net.minecraft.world.ticks.SavedTick<>("stone", new BlockPos(17, 64, -3), 5,
                net.minecraft.world.ticks.TickPriority.HIGH);
        var due = saved.unpack(100L, 7L);
        check("SavedTick.unpack", due.triggerTick() + " " + due.subTickOrder() + " " + due.priority(), "105 7 HIGH");
        check("ScheduledTick.toSavedTick", due.toSavedTick(102L).equals(new net.minecraft.world.ticks.SavedTick<>(
                "stone", new BlockPos(17, 64, -3), 3, net.minecraft.world.ticks.TickPriority.HIGH)), true);
        check("SavedTick.filterTickListForChunk", net.minecraft.world.ticks.SavedTick.filterTickListForChunk(
                java.util.List.of(saved), new net.minecraft.world.level.ChunkPos(1, -1)).size() + " "
                + net.minecraft.world.ticks.SavedTick.filterTickListForChunk(java.util.List.of(saved),
                new net.minecraft.world.level.ChunkPos(0, 0)).size(), "1 0");
        // Lithium's inactive navigations copy the level's set as it is made; Yumi MC Core sets the game's stream as
        // System.out (D-349).
        String mobs;
        try {
            var f = ServerLevel.class.getDeclaredField("navigatingMobs");
            f.setAccessible(true);
            mobs = String.valueOf(((java.util.Set<?>) f.get(new ServerLevel("minecraft:overworld", 0, null))).size());
        } catch (ReflectiveOperationException e) {
            mobs = String.valueOf(e);
        }
        check("ServerLevel.navigatingMobs", mobs, "0");
        check("DebugLoggedPrintStream is a PrintStream", (Object) new net.minecraft.server.DebugLoggedPrintStream(
                "STDOUT", java.io.OutputStream.nullOutputStream()) instanceof java.io.PrintStream, true);
    }
}
