package kiln;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;

/**
 * The game's items on the ground in a server level, for the mods' code that looks for them ({@code
 * Level.getEntitiesOfClass(ItemEntity.class, box, filter)}, D-243). Horizon keeps them: Kiln asks the game for those
 * whose box meets a box ({@code item_entities <dimension> <x0> <y0> <z0> <x1> <y1> <z1>}, answered as one entry per
 * item, separated by U+001E: {@code <id> <x> <y> <z> <pickup delay> <age> <stack's SNBT>}), each a stand-in of Horizon's
 * id, the same one for the same id within a call. What the mods' code did to one goes back at the call's end, as the
 * game would have it at once:
 * <ul>
 * <li>a stack it changed ({@code setItem}, or the stack's own {@code setCount}: easeon-ss-dropbooster) is the entity's
 * new stack, an empty one or a {@code discard} takes the entity away ({@code item_entity <id> <SNBT or ->});</li>
 * <li>one a mod's code had a player touch ({@code ItemEntity.playerTouch}, easeon-ss-pickupradius) goes to that
 * player as the game's pickup: into their inventory as {@code Inventory.add} places it, the rest left on the ground
 * ({@code pickup <id> <player's UUID>}).</li>
 * </ul>
 * Only on the server's thread, during a call; elsewhere (the window's level) there are none.
 */
public final class WorldItems {
    private WorldItems() {}

    /** An item handed to the mods this call, and its stack as the game had it. */
    private record Seen(ItemEntity entity, int id, String before) {}

    /** This call's items, in the order the game gave them. */
    private static final List<Seen> SEEN = new ArrayList<>();

    /** The game's items in {@code level} whose box meets {@code box}; none outside a server call. */
    public static List<ItemEntity> in(ServerLevel level, AABB box) {
        if (!Server.inCall() || box == null) {
            return List.of();
        }
        String answer = Server.ask("item_entities", level.dimension().identifier().toString(), number(box.minX),
                number(box.minY), number(box.minZ), number(box.maxX), number(box.maxY), number(box.maxZ));
        List<ItemEntity> found = new ArrayList<>();
        if (answer == null || answer.isEmpty()) {
            return found;
        }
        for (String entry : answer.split("\u001e")) {
            String[] f = entry.split(" ", 7);
            if (f.length < 7) {
                continue;
            }
            try {
                int id = Integer.parseInt(f[0]);
                ItemEntity known = known(id);
                if (known != null) {
                    found.add(known);
                    continue;
                }
                ItemStack stack = ItemStack.kiln$fromSnbt(f[6]);
                ItemEntity item = new ItemEntity(level, Double.parseDouble(f[1]), Double.parseDouble(f[2]),
                        Double.parseDouble(f[3]), stack);
                item.kiln$horizon(Integer.parseInt(f[4]), Integer.parseInt(f[5]));
                SEEN.add(new Seen(item, id, stack.kiln$snbt()));
                found.add(item);
            } catch (RuntimeException e) {
                // An entry Kiln can't read (an item it has no stand-in for): left out.
            }
        }
        return found;
    }

    private static ItemEntity known(int id) {
        for (Seen seen : SEEN) {
            if (seen.id() == id) {
                return seen.entity();
            }
        }
        return null;
    }

    private static String number(double v) {
        return Double.toString(v);
    }

    /** At a server call's end: what the mods' code did to the items it was handed, as effects; the call's are let go. */
    static void save() {
        for (Seen seen : SEEN) {
            ItemEntity item = seen.entity();
            ItemStack now = item.getItem();
            ServerPlayer picker = item.kiln$touchedBy();
            if (picker != null && !item.isRemoved() && !now.isEmpty()) {
                Server.effect("pickup " + seen.id() + " " + picker.getUUID());
                continue;
            }
            if (item.isRemoved() || now.isEmpty()) {
                Server.effect("item_entity " + seen.id() + " -");
            } else if (!now.kiln$snbt().equals(seen.before())) {
                Server.effect("item_entity " + seen.id() + " " + now.kiln$snbt());
            }
        }
        SEEN.clear();
    }

    /** A call that failed: what its code did to the items goes nowhere. */
    static void drop() {
        SEEN.clear();
    }
}
