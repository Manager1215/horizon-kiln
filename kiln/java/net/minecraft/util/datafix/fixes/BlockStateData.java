package net.minecraft.util.datafix.fixes;

import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import com.mojang.serialization.Dynamic;
import com.mojang.serialization.JsonOps;
import java.util.HashMap;
import java.util.Map;

/**
 * Kiln's stand-in of the game's table of the block states before 1.13 (numeric id and meta) and the states they became
 * (D-350). The game's class builds it as it loads, each entry through {@link #register}, where mods hook in to keep a
 * copy (Litematica, for its old schematics: with none it throws as the world loads, and the rest of its world setup is
 * skipped). The game's entries are its own data and are not repeated: Kiln's table holds air (id 0) only, registered
 * the same way, so a mod's hook sees a table being built and the old states it knows are air's.
 */
public class BlockStateData {
    private static final Map<Integer, Dynamic<?>> BY_ID = new HashMap<>();
    private static final Map<String, Dynamic<?>> BY_NAME = new HashMap<>();

    static {
        register(0, state("minecraft:air"), state("minecraft:air"));
    }

    public BlockStateData() {}

    private static Dynamic<?> state(String name) {
        JsonObject tag = new JsonObject();
        tag.add("Name", new JsonPrimitive(name));
        return new Dynamic<>(JsonOps.INSTANCE, tag);
    }

    /** One entry of the table: the state an id became, and the old states it stood for. */
    private static void register(int id, Dynamic<?> newState, Dynamic<?>... oldStates) {
        BY_ID.put(id, newState);
        for (Dynamic<?> old : oldStates) {
            BY_NAME.putIfAbsent(old.get("Name").asString(""), newState);
        }
    }

    /** The block a name of before 1.13 became: the name itself when the table doesn't know it. */
    public static String upgradeBlock(String name) {
        Dynamic<?> state = BY_NAME.get(name);
        return state == null ? name : state.get("Name").asString(name);
    }

    /** The state an id became: air's when the table doesn't know it, as the game gives for an unknown id. */
    public static Dynamic<?> getTag(int id) {
        Dynamic<?> state = BY_ID.get(id);
        return state != null ? state : BY_ID.get(0);
    }
}
