package kiln;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.level.ServerPlayer;

/**
 * What the mods' mixins add to a player, kept from one of Kiln's calls to the next (D-308). The game has one
 * {@code ServerPlayer} for a player while they play, and a mixin's field on it (Balm's persistent data, NetherPortalFix's
 * return portals in it) lives as long; Kiln makes a new stand-in for each server call, as Horizon describes the player
 * then. So each instance field a mixin merged into a stand-in class (the class's fields after Mixin applied, less
 * those it had before, Kiln's own and the ones Kiln added for a mixin's {@code @Shadow}) is copied from the last
 * stand-in of the same player into the new one, after its constructor: the mods see their own state, the game's
 * state stays Horizon's. Forgotten when another world opens. Not saved with the world (Kiln saves no player data).
 */
public final class MixinFields {
    /** The fields mixins merged, by class name (dotted). */
    private static final Map<String, List<String>> ADDED = new ConcurrentHashMap<>();
    /** The reflective fields, by class. */
    private static final Map<Class<?>, List<Field>> FIELDS = new ConcurrentHashMap<>();
    /** The last stand-in made of each player. */
    private static final Map<UUID, ServerPlayer> LAST = new HashMap<>();

    private MixinFields() {}

    /** Mixin merged these instance fields into {@code dotted} (Kiln's Mixin, after a class's mixins applied). */
    public static void added(String dotted, List<String> names) {
        if (!names.isEmpty()) {
            ADDED.put(dotted, List.copyOf(names));
            FIELDS.clear();
        }
    }

    /** The names of the instance fields mixins merged into {@code dotted}; none when it has no mixin's. */
    public static List<String> of(String dotted) {
        return ADDED.getOrDefault(dotted, List.of());
    }

    /**
     * A new stand-in of a player is made: what the mods' mixins added to the last one of the same player is copied
     * into it (the same objects: a mod's tag goes on being changed in place).
     */
    public static void carry(ServerPlayer fresh) {
        if (ADDED.isEmpty() || fresh == null) {
            return;
        }
        UUID id = fresh.getUUID();
        if (id == null || (id.getMostSignificantBits() == 0 && id.getLeastSignificantBits() == 0)) {
            return;
        }
        ServerPlayer before;
        synchronized (LAST) {
            before = LAST.put(id, fresh);
        }
        if (before == null || before == fresh) {
            return;
        }
        for (Field f : fields(fresh.getClass())) {
            try {
                f.set(fresh, f.get(before));
            } catch (ReflectiveOperationException | RuntimeException e) {
                Mixins.say("Kiln couldn't keep " + f.getDeclaringClass().getSimpleName() + "." + f.getName()
                        + " of a player across calls: " + e);
            }
        }
    }

    /** Another world: its players are other ones. */
    public static void forget() {
        synchronized (LAST) {
            LAST.clear();
        }
    }

    private static List<Field> fields(Class<?> type) {
        return FIELDS.computeIfAbsent(type, t -> {
            List<Field> all = new ArrayList<>();
            for (Class<?> c = t; c != null && c != Object.class; c = c.getSuperclass()) {
                for (String name : of(c.getName())) {
                    try {
                        Field f = c.getDeclaredField(name);
                        if (Modifier.isStatic(f.getModifiers())) {
                            continue;
                        }
                        f.setAccessible(true);
                        all.add(f);
                    } catch (NoSuchFieldException | RuntimeException e) {
                        // A field Mixin named and the loaded class hasn't: nothing to keep.
                    }
                }
            }
            return List.copyOf(all);
        });
    }
}
