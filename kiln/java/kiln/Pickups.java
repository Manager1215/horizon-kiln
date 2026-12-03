package kiln;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundTakeItemEntityPacket;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;

/**
 * Horizon's pickups, for the mods' mixins into the game's {@code ClientPacketListener.handleTakeItemEntity} (Pick Up
 * Notifier: a notice of what the player picked up), D-304. Horizon takes items and orbs from the ground in Rust;
 * horizon-gaps {@code pickups} notes each, and Kiln sends them ({@code take_item <kind> <id> <taker> <what> <x y z>})
 * while a mod's mixin is in that method ({@link #wanted}, which {@link Back} says as {@code pickups}). Each becomes,
 * after the next client tick, the game's packet of a pickup, handled by the client's connection with the taken entity
 * in the level ({@link #taken(int)}) for the call.
 *
 * <p>A mod's server code may tell its client of the same pickup with the server's entity (Pick Up Notifier's own
 * message, by the item's id): the server's stand-in of a touched item ({@link #touched}) is kept in the client's level
 * too, and the client's packet names it when its item is the same, so the mod sees one pickup, as in the game. The
 * game's connection brings the mod's message before the packet (both are sent at the touch, in that order), and a mod
 * may count on it (Pick Up Notifier notes the message's entity so its packet adds nothing). Horizon's pickup may reach
 * the window before the server's Java ran the touch (another thread), so an item's pickup waits, while the touch is
 * bridged ({@code item_picked_up}), for its stand-in to be touched, then until the parts the server sent since the
 * touch have come to the window; at most {@link #WAIT_TICKS} in all (D-358).
 */
public final class Pickups {
    private Pickups() {}

    /** How many client ticks a taken entity stays in the level for the mods that ask for it then. */
    private static final int KEEP_TICKS = 40;
    /** How many client ticks a pickup's packet waits at most for the server's messages sent at its touch. */
    private static final int WAIT_TICKS = 20;

    /** The pickups that came since the last tick: kind, Horizon's id, taker, what, "x y z". */
    private static final List<String[]> CAME = new ArrayList<>();
    /** The entities taken lately, by their Java id, and the client tick each is kept until. */
    private static final Map<Integer, Entity> KEPT = new LinkedHashMap<>();
    private static final Map<Integer, Integer> UNTIL = new LinkedHashMap<>();
    /** The server's stand-ins of items touched lately, oldest first (the server's rows run on other threads too). */
    private static final List<ItemEntity> TOUCHED = new ArrayList<>();
    /** Each touched stand-in's stack as it lay on the ground when touched. */
    private static final Map<ItemEntity, ItemStack> LAY = new java.util.IdentityHashMap<>();
    /** Each touched stand-in's counts of the parts sent to the players and come to the window, when touched. */
    private static final Map<ItemEntity, int[]> PARTS = new java.util.IdentityHashMap<>();
    /** The item pickups that wait for their touch and the server's messages: the pickup's fields, the tick it came. */
    private static final List<Object[]> WAITING = new ArrayList<>();
    /** The parts' counts at the touch of each stand-in a packet named, until its packet is handled. */
    private static final Map<ItemEntity, int[]> MATCHED = new java.util.IdentityHashMap<>();
    private static int ticks;
    /** Whether a mod's mixin went into handleTakeItemEntity; asked once. */
    private static Boolean wanted;
    private static boolean said;
    private static boolean saidHandled;
    private static boolean saidCame;
    private static boolean saidDropped;
    private static boolean saidWaited;

    /**
     * Whether a mod's mixin is in {@code ClientPacketListener.handleTakeItemEntity}: Mixin merges its handlers into the
     * class as methods of their own, named with a {@code $}, whose first parameter is the target's (the packet).
     */
    static boolean wanted() {
        if (wanted == null) {
            boolean mixed = false;
            for (Method method : ClientPacketListener.class.getDeclaredMethods()) {
                String name = method.getName();
                Class<?>[] types = method.getParameterTypes();
                if (name.indexOf('$') >= 0 && !name.startsWith("kiln$") && !name.startsWith("lambda$")
                        && !name.startsWith("access$") && types.length > 0
                        && types[0] == ClientboundTakeItemEntityPacket.class) {
                    mixed = true;
                    break;
                }
            }
            wanted = mixed;
            if (mixed) {
                Mixins.say("Kiln: a mod's mixin is in the client's pickups; Horizon's pickups are sent to it (D-304)");
            }
        }
        return wanted;
    }

    /** A pickup ({@code take_item}, from {@link Host}), for the next tick. */
    static void came(String[] f) {
        if (f.length > 5) {
            CAME.add(new String[] {f[1], f[2], f[3], f[4], f[5]});
            if (!saidCame) {
                saidCame = true;
                Native.log("Kiln: one of Horizon's pickups came: kind " + f[1] + ", " + f[4] + " (D-304, said once)");
            }
        } else if (!saidDropped) {
            saidDropped = true;
            Native.log("Kiln: a pickup came with " + f.length + " fields, left out (D-304, said once)");
        }
    }

    /** The server's stand-in of an item a player touched (the bridge's {@code item_entity}), kept a moment. */
    public static synchronized void touched(ItemEntity item) {
        TOUCHED.add(item);
        trace("the server touched stand-in " + item.getId() + " of " + item.getItem());
        // Its stack as it lay there: the touch's playerTouch may empty the stand-in's own (D-358).
        ItemStack lay = item.getItem();
        LAY.put(item, lay == null ? ItemStack.EMPTY : lay.copy());
        PARTS.put(item, new int[] {Net.SENT.get(), Net.HEARD.get()});
        while (TOUCHED.size() > 16) {
            ItemEntity old = TOUCHED.remove(0);
            LAY.remove(old);
            PARTS.remove(old);
        }
        keep(item);
    }

    /** An entity taken lately, by its Java id; null for none. */
    public static synchronized Entity taken(int id) {
        Entity entity = KEPT.get(id);
        if (traced < 12) {
            StringBuilder frames = new StringBuilder();
            StackTraceElement[] stack = new Throwable().getStackTrace();
            for (int i = 2; i < Math.min(stack.length, 7); i++) {
                frames.append(" < ").append(stack[i].getClassName()).append('.').append(stack[i].getMethodName());
            }
            trace("the client's level asked for taken entity " + id + ": " + (entity == null ? "none" : entity) + frames);
        }
        return entity;
    }

    /** How many lines {@link #trace} said: the first few of a game's pickups, under KILN_PICKUP_TRACE (a try, D-358). */
    private static int traced = System.getenv("KILN_PICKUP_TRACE") == null ? 12 : 0;

    /** A line of a pickup's way, for the first few. */
    private static synchronized void trace(String line) {
        if (traced < 12) {
            traced++;
            Native.log("Kiln: pickup trace: " + line + " (D-358)");
        }
    }

    /** The connection handled a pickup of {@code entity}: said once in Kiln's log, for a try. */
    public static void handled(Entity entity, int amount) {
        if (!saidHandled) {
            saidHandled = true;
            String what = entity instanceof ItemEntity item ? amount + " of " + item.getItem().getItem()
                    : entity instanceof ExperienceOrb orb ? "an experience orb of " + orb.getValue() : entity.toString();
            Native.log("Kiln: a pickup reached the client's handleTakeItemEntity: " + what + " (D-304, said once)");
        }
    }

    private static synchronized void keep(Entity entity) {
        KEPT.put(entity.getId(), entity);
        UNTIL.put(entity.getId(), ticks + KEEP_TICKS);
    }

    /** The server's stand-in touched lately whose item is {@code stack}'s, taken out; null for none. */
    private static synchronized ItemEntity standIn(ItemStack stack) {
        for (Iterator<ItemEntity> it = TOUCHED.iterator(); it.hasNext();) {
            ItemEntity item = it.next();
            ItemStack had = LAY.getOrDefault(item, item.getItem());
            if (had != null && had.getItem() == stack.getItem() && had.getCount() == stack.getCount()) {
                it.remove();
                int[] parts = PARTS.remove(item);
                if (parts != null) {
                    MATCHED.put(item, parts);
                }
                return item;
            }
        }
        return null;
    }

    /** After the client's tick: each pickup that came, as the game's packet of it to the client's connection. */
    static void take(Minecraft mc) {
        synchronized (Pickups.class) {
            ticks++;
            for (Iterator<Map.Entry<Integer, Integer>> it = UNTIL.entrySet().iterator(); it.hasNext();) {
                Map.Entry<Integer, Integer> e = it.next();
                if (e.getValue() < ticks) {
                    KEPT.remove(e.getKey());
                    it.remove();
                }
            }
        }
        if (CAME.isEmpty() && WAITING.isEmpty()) {
            return;
        }
        List<String[]> came = new ArrayList<>(CAME);
        CAME.clear();
        ClientPacketListener connection = mc.getConnection();
        if (mc.level == null || mc.player == null || connection == null) {
            if (!saidDropped) {
                saidDropped = true;
                Native.log("Kiln: Horizon's pickups left out: no " + (mc.level == null ? "level" : mc.player == null
                        ? "player" : "connection") + " (D-304, said once)");
            }
            return;
        }
        List<Object[]> due = new ArrayList<>(WAITING);
        WAITING.clear();
        for (String[] p : came) {
            due.add(new Object[] {p, ticks});
        }
        for (Object[] w : due) {
            try {
                if (!take(mc, connection, (String[]) w[0], ticks - (int) w[1] >= WAIT_TICKS)) {
                    WAITING.add(w);
                }
            } catch (RuntimeException | LinkageError thrown) {
                Mixins.threw(thrown, "a pickup (ClientPacketListener.handleTakeItemEntity)");
            }
        }
    }

    /** A stand-in matched by a pickup that waits: touched again, for its next try. */
    private static synchronized void unmatch(ItemEntity item) {
        int[] parts = MATCHED.remove(item);
        TOUCHED.add(0, item);
        if (parts != null) {
            PARTS.put(item, parts);
        }
    }

    /** Whether the parts the server sent since {@code standIn} was touched have all come to the window. */
    private static boolean heard(ItemEntity standIn) {
        int[] at;
        synchronized (Pickups.class) {
            at = MATCHED.get(standIn);
        }
        return at == null || Net.HEARD.get() - at[1] >= Net.SENT.get() - at[0];
    }

    /** A pickup to the client's connection; false when it waits ({@code late}: it waited long enough). */
    private static boolean take(Minecraft mc, ClientPacketListener connection, String[] p, boolean late) {
        String[] at = p[4].split(" ");
        if (at.length != 3) {
            return true;
        }
        double x = Double.parseDouble(at[0]);
        double y = Double.parseDouble(at[1]);
        double z = Double.parseDouble(at[2]);
        Entity entity;
        int amount;
        switch (p[0]) {
            case "0" -> {
                ItemStack stack = ItemStack.kiln$fromSnbt(p[3]);
                if (stack == null || stack.isEmpty()) {
                    if (!saidDropped) {
                        saidDropped = true;
                        Native.log("Kiln: a pickup's item is not one Kiln knows: " + p[3] + " (D-304, said once)");
                    }
                    return true;
                }
                ItemEntity standIn = standIn(stack);
                trace("Horizon's pickup of " + stack + ": stand-in " + (standIn == null ? "none" : standIn.getId())
                        + ", touch bridged " + Bridge.hooked("item_picked_up") + ", heard "
                        + (standIn == null || heard(standIn)) + ", late " + late + ", touched " + TOUCHED.size());
                if (!late && (standIn == null ? Bridge.hooked("item_picked_up") : !heard(standIn))) {
                    // Its touch on the server, and what the server's code sent at it, come first (D-358).
                    if (standIn != null) {
                        unmatch(standIn);
                    }
                    if (!saidWaited) {
                        saidWaited = true;
                        Mixins.say("Kiln: a pickup waits for its touch on the server and the server's messages sent at"
                                + " it (D-358, said once)");
                    }
                    return false;
                }
                entity = standIn != null ? standIn : new ItemEntity(mc.level, x, y, z, stack);
                amount = stack.getCount();
            }
            case "1" -> {
                entity = new ExperienceOrb(mc.level, x, y, z, Integer.parseInt(p[3]));
                amount = 1;
            }
            // Arrows and tridents: Kiln has no client entity for them yet.
            default -> {
                return true;
            }
        }
        keep(entity);
        int taker = p[2].isEmpty() ? mc.player.getId() : Integer.parseInt(p[2]);
        if (!said) {
            said = true;
            Mixins.say("Kiln: one of Horizon's pickups (kind " + p[0] + ") goes to the client's connection, for the mods'"
                    + " mixins in handleTakeItemEntity (D-304, said once)");
        }
        if (entity instanceof ItemEntity item) {
            synchronized (Pickups.class) {
                MATCHED.remove(item);
                LAY.remove(item);
            }
        }
        trace("the packet names entity " + entity.getId() + ", taker " + taker + ", amount " + amount);
        connection.handleTakeItemEntity(new ClientboundTakeItemEntityPacket(entity.getId(), taker, amount));
        return true;
    }
}
