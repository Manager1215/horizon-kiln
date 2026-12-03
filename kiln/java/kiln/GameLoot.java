package kiln;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.fabricmc.fabric.api.loot.v3.LootTableSource;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.entries.LootPoolEntryContainer;
import net.minecraft.world.level.storage.loot.functions.LootItemFunction;
import net.minecraft.world.level.storage.loot.functions.SetItemCountFunction;
import net.minecraft.world.level.storage.loot.providers.number.ints.ConstantValue;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProvider;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders;
import net.minecraft.world.level.storage.loot.providers.number.ints.UniformGenerator;

/**
 * The game's loot tables in Java, read for a mod that looks at them (D-341): a recipe viewer's pages for loot (Just
 * Enough Resources, Advanced Loot Info) ask {@code server.reloadableRegistries().getLootTable(key)}. Horizon rolls the
 * tables in Rust; Kiln reads the same files, the mods' jars' {@code data/<ns>/loot_table} over the game's resources'
 * ({@code kiln.resources}), and the mods' changes (Fabric's {@code LootTableEvents.MODIFY}) on top, as Fabric gives a
 * loaded table to them. What a viewer shows is kept: the pools' rolls, their item entries (inside alternatives, groups
 * and sequences too), each entry's weight and its {@code set_count}. Conditions, other functions, tag, nested-table and
 * dynamic entries are left out: a viewer shows an item without its "killed by a player" note, or not at all.
 */
public final class GameLoot {
    private static final Map<String, LootTable> TABLES = new ConcurrentHashMap<>();
    private static final HolderLookup.Provider REGISTRIES = new HolderLookup.Provider() {};

    private GameLoot() {}

    /** The key of the table {@code id}. */
    public static ResourceKey<LootTable> key(Identifier id) {
        return ResourceKey.create(net.minecraft.core.registries.Registries.LOOT_TABLE, id);
    }

    /** The table {@code key}, or {@link LootTable#EMPTY} when no file has it. */
    public static LootTable table(ResourceKey<LootTable> key) {
        if (key == null) {
            return LootTable.EMPTY;
        }
        return TABLES.computeIfAbsent(key.identifier().toString(), id -> read(key));
    }

    private static volatile net.minecraft.core.MappedRegistry<LootTable> registry;

    /**
     * Every table as a registry (the reloadable registries' {@code loot_table}): each file under
     * {@code data/<ns>/loot_table} of the mods' jars and the game's resources, read once, in id order.
     */
    public static net.minecraft.core.MappedRegistry<LootTable> registry() {
        net.minecraft.core.MappedRegistry<LootTable> all = registry;
        if (all != null) {
            return all;
        }
        synchronized (GameLoot.class) {
            if (registry == null) {
                java.util.TreeSet<String> ids = new java.util.TreeSet<>();
                try {
                    for (net.fabricmc.loader.api.ModContainer mod
                            : net.fabricmc.loader.api.FabricLoader.getInstance().getAllMods()) {
                        for (Path root : mod.getRootPaths()) {
                            ids(root.resolve("data"), ids);
                        }
                    }
                } catch (RuntimeException e) {
                    Native.log("Kiln can't list the mods' loot tables: " + e);
                }
                String resources = System.getProperty("kiln.resources", "");
                if (!resources.isEmpty()) {
                    ids(Path.of(resources).resolve("data"), ids);
                }
                net.minecraft.core.MappedRegistry<LootTable> made =
                        new net.minecraft.core.MappedRegistry<>(net.minecraft.core.registries.Registries.LOOT_TABLE);
                for (String id : ids) {
                    Identifier parsed = Identifier.tryParse(id);
                    if (parsed != null) {
                        ResourceKey<LootTable> key = key(parsed);
                        made.kiln$add(key, table(key));
                    }
                }
                registry = made;
            }
            return registry;
        }
    }

    /** The ids of the tables under {@code data} (its {@code <ns>/loot_table/**.json}). */
    private static void ids(Path data, java.util.Set<String> out) {
        if (!Files.isDirectory(data)) {
            return;
        }
        try (java.util.stream.Stream<Path> namespaces = Files.list(data)) {
            for (Path ns : (Iterable<Path>) namespaces::iterator) {
                Path tables = ns.resolve("loot_table");
                if (!Files.isDirectory(tables)) {
                    continue;
                }
                try (java.util.stream.Stream<Path> files = Files.walk(tables)) {
                    files.filter(f -> f.getFileName().toString().endsWith(".json")).forEach(f -> {
                        String path = tables.relativize(f).toString().replace('\\', '/');
                        String name = ns.getFileName().toString().replace("/", "");
                        out.add(name + ":" + path.substring(0, path.length() - ".json".length()));
                    });
                }
            }
        } catch (IOException | RuntimeException e) {
            Native.log("Kiln can't list loot tables in " + data + ": " + e);
        }
    }

    private static LootTable read(ResourceKey<LootTable> key) {
        Identifier id = key.identifier();
        JsonObject json = file(id);
        LootTable.Builder table = LootTable.lootTable();
        if (json != null) {
            try {
                for (JsonElement pool : array(json.get("pools"))) {
                    if (pool.isJsonObject()) {
                        table.pool(pool(pool.getAsJsonObject()));
                    }
                }
            } catch (RuntimeException e) {
                Native.log("Kiln can't read loot table " + id + ": " + e);
            }
        }
        try {
            LootTableEvents.MODIFY.invoker().modifyLootTable(key, table,
                    id.getNamespace().equals("minecraft") ? LootTableSource.VANILLA : LootTableSource.MOD, REGISTRIES);
        } catch (RuntimeException | LinkageError e) {
            Native.log("a mod's change to loot table " + id + " failed: " + e);
        }
        LootTable built = table.build();
        return json == null && built.pools.isEmpty() ? LootTable.EMPTY : built;
    }

    /** The table's file: a mod's own (or one over the game's) first, then the game's. */
    private static JsonObject file(Identifier id) {
        String path = "data/" + id.getNamespace() + "/loot_table/" + id.getPath() + ".json";
        try {
            for (net.fabricmc.loader.api.ModContainer mod
                    : net.fabricmc.loader.api.FabricLoader.getInstance().getAllMods()) {
                for (Path root : mod.getRootPaths()) {
                    JsonObject json = parse(root.resolve(path));
                    if (json != null) {
                        return json;
                    }
                }
            }
        } catch (RuntimeException e) {
            Native.log("Kiln can't look for loot table " + id + " in the mods: " + e);
        }
        String resources = System.getProperty("kiln.resources", "");
        return resources.isEmpty() ? null : parse(Path.of(resources).resolve(path));
    }

    private static JsonObject parse(Path file) {
        if (!Files.isRegularFile(file)) {
            return null;
        }
        try {
            JsonElement json = JsonParser.parseString(Files.readString(file));
            return json.isJsonObject() ? json.getAsJsonObject() : null;
        } catch (IOException | RuntimeException e) {
            Native.log("Kiln can't read " + file + ": " + e);
            return null;
        }
    }

    private static LootPool pool(JsonObject json) {
        LootPool.Builder pool = LootPool.lootPool().setRolls(Holder.direct(number(json.get("rolls"))));
        List<LootPoolEntryContainer> entries = new ArrayList<>();
        for (JsonElement entry : array(json.get("entries"))) {
            entries(entry, entries);
        }
        entries.forEach(pool::add);
        return pool.build();
    }

    /** The item entries of {@code json}: itself, or those of its children (alternatives, group, sequence). */
    private static void entries(JsonElement json, List<LootPoolEntryContainer> out) {
        if (!json.isJsonObject()) {
            return;
        }
        JsonObject entry = json.getAsJsonObject();
        String type = string(entry, "type");
        if (entry.has("children")) {
            for (JsonElement child : array(entry.get("children"))) {
                entries(child, out);
            }
            return;
        }
        if (!type.equals("minecraft:item") && !type.equals("item")) {
            return;
        }
        Identifier name = Identifier.tryParse(string(entry, "name"));
        if (name == null || !BuiltInRegistries.ITEM.containsKey(name)) {
            return;
        }
        Item item = BuiltInRegistries.ITEM.getValue(name);
        List<LootItemFunction> functions = new ArrayList<>();
        for (JsonElement modifier : array(entry.get("modifier"))) {
            LootItemFunction function = function(modifier);
            if (function != null) {
                functions.add(function);
            }
        }
        // The game's entry holds one modifier (a sequence when its file lists several); a viewer reads a count from a
        // set_count, so that one stands for the sequence.
        Optional<Holder<LootItemFunction>> modifier = functions.isEmpty() ? Optional.empty()
                : Optional.of(Holder.direct(functions.get(0)));
        out.add(new LootItem(item, integer(entry, "weight", 1), integer(entry, "quality", 0), Optional.empty(),
                modifier, functions));
    }

    private static LootItemFunction function(JsonElement json) {
        if (!json.isJsonObject()) {
            return null;
        }
        JsonObject f = json.getAsJsonObject();
        String type = string(f, "type");
        if (type.isEmpty()) {
            type = string(f, "function");
        }
        if (!type.equals("minecraft:set_count") && !type.equals("set_count")) {
            return null;
        }
        boolean add = f.has("add") && f.get("add").getAsBoolean();
        return SetItemCountFunction.setCount(Holder.direct(number(f.get("count"))), add).build();
    }

    /** A whole number as the format writes one: a constant, {@code uniform}, {@code binomial}, or 1. */
    static ContextIntProvider number(JsonElement json) {
        if (json == null || json.isJsonNull()) {
            return new ConstantValue(1);
        }
        if (json.isJsonPrimitive() && json.getAsJsonPrimitive().isNumber()) {
            return new ConstantValue((int) Math.floor(json.getAsDouble()));
        }
        if (!json.isJsonObject()) {
            return new ConstantValue(1);
        }
        JsonObject n = json.getAsJsonObject();
        String type = string(n, "type");
        return switch (type.startsWith("minecraft:") ? type.substring("minecraft:".length()) : type) {
            case "constant" -> number(n.get("value"));
            case "uniform" -> new UniformGenerator(Holder.direct(number(n.get("min"))),
                    Holder.direct(number(n.get("max"))));
            case "binomial" -> ContextIntProviders.between(0, number(n.get("n")).kiln$max()).value();
            default -> n.has("min") || n.has("max")
                    ? ContextIntProviders.between(number(n.get("min")).kiln$min(), number(n.get("max")).kiln$max()).value()
                    : new ConstantValue(1);
        };
    }

    private static JsonArray array(JsonElement json) {
        JsonArray out = new JsonArray();
        if (json == null || json.isJsonNull()) {
            return out;
        }
        if (json.isJsonArray()) {
            return json.getAsJsonArray();
        }
        out.add(json);
        return out;
    }

    private static String string(JsonObject json, String key) {
        JsonElement value = json.get(key);
        return value != null && value.isJsonPrimitive() ? value.getAsString() : "";
    }

    private static int integer(JsonObject json, String key, int otherwise) {
        JsonElement value = json.get(key);
        return value != null && value.isJsonPrimitive() && value.getAsJsonPrimitive().isNumber()
                ? value.getAsInt() : otherwise;
    }
}
