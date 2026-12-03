package kiln;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import java.io.IOException;
import java.io.Reader;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.SortedMap;
import java.util.TreeMap;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.StateHolder;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;

/**
 * The game's block states (D-235): each of the game's blocks with the properties the game gives it, read from the
 * game's prepared resources ({@code model-states.json}: each block's properties and their values; {@code facts.json}:
 * each block's default state). Kiln writes few of the game's block classes by hand (D-226), so a game block met as a
 * plain {@code Block} had no properties, and a mod's {@code Blocks.VINE.defaultBlockState().setValue(VineBlock.WEST,
 * true)} (The Lost Cities) failed: "has no property west". Now it has the game's, as the shared ones of
 * {@link BlockStateProperties} where one matches by name and values, else as a property of its own of that kind; and
 * its default state is the game's.
 */
public final class GameStates {
    private static Map<String, JsonObject> schemas;
    private static Map<String, SortedMap<String, String>> defaults;
    private static Map<String, List<Property<?>>> shared;

    private GameStates() {}

    /** The game's properties of block {@code id} that {@code builder} lacks, added to it; none for a mod's block. */
    public static void complete(StateDefinition.Builder<?, ?> builder, Identifier id) {
        if (!"minecraft".equals(id.getNamespace())) {
            return;
        }
        JsonObject schema = schemas().get(id.toString());
        if (schema == null) {
            return;
        }
        for (Map.Entry<String, JsonElement> e : schema.entrySet()) {
            if (builder.kiln$has(e.getKey()) || !(e.getValue() instanceof JsonObject values)) {
                continue;
            }
            // A property Kiln can't make is one less: never a game block that isn't made (its class's loading stops).
            try {
                Property<?> property = property(e.getKey(), values);
                if (property != null) {
                    builder.add(property);
                }
            } catch (RuntimeException failed) {
                System.err.println("Kiln: " + id + "'s property " + e.getKey() + ": " + failed);
            }
        }
    }

    /** {@code state} with the game's default values of block {@code id}, where its definition has the property. */
    public static <O, S extends StateHolder<O, S>> S withDefaults(StateDefinition<O, S> definition, S state,
            Identifier id) {
        if (!"minecraft".equals(id.getNamespace())) {
            return state;
        }
        SortedMap<String, String> values = defaults().get(id.toString());
        if (values == null) {
            return state;
        }
        for (Map.Entry<String, String> e : values.entrySet()) {
            Property<?> property = definition.getProperty(e.getKey());
            if (property != null) {
                try {
                    state = set(state, property, e.getValue());
                } catch (RuntimeException failed) {
                    System.err.println("Kiln: " + id + "'s default " + e.getKey() + ": " + failed);
                }
            }
        }
        return state;
    }

    private static <S extends StateHolder<?, S>, T extends Comparable<T>> S set(S state, Property<T> property,
            String name) {
        Optional<T> value = property.getValue(name);
        return value.isPresent() ? state.setValue(property, value.get()) : state;
    }

    /** The property {@code name} with the values the game's schema lists ({@code named} or {@code integer}). */
    static Property<?> property(String name, JsonObject values) {
        List<String> names = new ArrayList<>();
        if (values.get("named") != null && values.get("named").isJsonArray()) {
            values.getAsJsonArray("named").forEach(v -> names.add(v.getAsString()));
        } else if (values.get("integer") != null && values.get("integer").isJsonArray()
                && values.getAsJsonArray("integer").size() == 2) {
            int min = values.getAsJsonArray("integer").get(0).getAsInt();
            int max = values.getAsJsonArray("integer").get(1).getAsInt();
            for (int i = min; i <= max; i++) {
                names.add(Integer.toString(i));
            }
        }
        if (names.isEmpty()) {
            return null;
        }
        List<String> sorted = new ArrayList<>(names);
        sorted.sort(null);
        for (Property<?> candidate : shared().getOrDefault(name, List.of())) {
            if (sorted.equals(sortedNames(candidate)) && namesItself(candidate, sorted)) {
                return candidate;
            }
        }
        if (sorted.equals(List.of("false", "true"))) {
            return BooleanProperty.create(name);
        }
        if (values.get("integer") != null) {
            return IntegerProperty.create(name, Integer.parseInt(names.get(0)), Integer.parseInt(names.get(names.size() - 1)));
        }
        return new Named(name, names);
    }

    /**
     * A shared property's value names, sorted; null when it can't name them. An enum's constants are compared by their
     * lower-case names first, so the property of an enum Kiln has only generated (its {@code getSerializedName} a name
     * only, giving null) is never asked: asked while the game's blocks are made, it stopped their class's loading.
     */
    private static <T extends Comparable<T>> List<String> sortedNames(Property<T> property) {
        List<String> names = new ArrayList<>();
        try {
            for (T value : property.getPossibleValues()) {
                names.add(value instanceof Enum<?> e ? e.name().toLowerCase(java.util.Locale.ROOT) : property.getName(value));
            }
            if (names.contains(null)) {
                return null;
            }
            names.sort(null);
            return names;
        } catch (RuntimeException e) {
            return null;
        }
    }

    /** Whether an enum property's own names (its {@code getSerializedName}) are {@code sorted}, else false. */
    private static <T extends Comparable<T>> boolean namesItself(Property<T> property, List<String> sorted) {
        List<String> names = new ArrayList<>();
        try {
            for (T value : property.getPossibleValues()) {
                names.add(property.getName(value));
            }
        } catch (RuntimeException e) {
            return false;
        }
        if (names.contains(null)) {
            return false;
        }
        names.sort(null);
        return names.equals(sorted);
    }

    /** BlockStateProperties' properties, by name. */
    private static synchronized Map<String, List<Property<?>>> shared() {
        if (shared == null) {
            Map<String, List<Property<?>>> found = new HashMap<>();
            for (Field field : BlockStateProperties.class.getFields()) {
                if (Modifier.isStatic(field.getModifiers()) && Property.class.isAssignableFrom(field.getType())) {
                    try {
                        Property<?> property = (Property<?>) field.get(null);
                        if (property != null) {
                            found.computeIfAbsent(property.getName(), k -> new ArrayList<>()).add(property);
                        }
                    } catch (IllegalAccessException e) {
                        // A field Kiln can't read is one less to match.
                    }
                }
            }
            shared = found;
        }
        return shared;
    }

    /** A property of the game's values that has no class in Kiln (a game block's own enum): its values by name. */
    static final class Named extends Property<String> {
        private final List<String> values;

        Named(String name, List<String> values) {
            super(name, String.class);
            this.values = List.copyOf(values);
        }

        @Override
        public List<String> getPossibleValues() {
            return values;
        }

        @Override
        public String getName(String value) {
            return value;
        }

        @Override
        public Optional<String> getValue(String name) {
            return values.contains(name) ? Optional.of(name) : Optional.empty();
        }
    }

    private static Path resource(String name) {
        String resources = System.getProperty("kiln.resources", "");
        Path file = resources.isEmpty() ? null : Path.of(resources, name);
        return file != null && Files.isRegularFile(file) ? file : null;
    }

    /** Each game block's properties and their values, from {@code model-states.json}; none without it. */
    private static synchronized Map<String, JsonObject> schemas() {
        if (schemas != null) {
            return schemas;
        }
        schemas = new HashMap<>();
        Path file = resource("model-states.json");
        if (file == null) {
            return schemas;
        }
        try (Reader in = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            for (Map.Entry<String, JsonElement> e : JsonParser.parseReader(in).getAsJsonObject().entrySet()) {
                if (e.getValue() instanceof JsonObject block && block.get("schema") instanceof JsonObject schema) {
                    schemas.put(e.getKey(), schema);
                }
            }
        } catch (IOException | RuntimeException e) {
            System.err.println("Kiln: the game's block states: " + e);
        }
        return schemas;
    }

    /**
     * Each game block's default state's values, from {@code facts.json}: its {@code states} list (each a state's
     * block, flags, text and {@code {"properties": ..., "id": ...}}, by the game's state id) and {@code defaults}
     * (each block's default state id). Read as a stream: the file is large, and only the defaults are kept.
     */
    private static synchronized Map<String, SortedMap<String, String>> defaults() {
        if (defaults != null) {
            return defaults;
        }
        defaults = new HashMap<>();
        Path file = resource("facts.json");
        if (file == null) {
            return defaults;
        }
        List<JsonObject> states = new ArrayList<>();
        Map<String, Integer> ids = new HashMap<>();
        try (JsonReader in = new JsonReader(Files.newBufferedReader(file, StandardCharsets.UTF_8))) {
            in.beginObject();
            while (in.hasNext()) {
                String key = in.nextName();
                if ("states".equals(key) && in.peek() == JsonToken.BEGIN_ARRAY) {
                    in.beginArray();
                    while (in.hasNext()) {
                        JsonElement state = JsonParser.parseReader(in);
                        JsonObject properties = null;
                        if (state.isJsonArray() && state.getAsJsonArray().size() > 4
                                && state.getAsJsonArray().get(4) instanceof JsonObject facts
                                && facts.get("properties") instanceof JsonObject p) {
                            properties = p;
                        }
                        states.add(properties);
                    }
                    in.endArray();
                } else if ("defaults".equals(key) && in.peek() == JsonToken.BEGIN_OBJECT) {
                    in.beginObject();
                    while (in.hasNext()) {
                        String block = in.nextName();
                        if (in.peek() == JsonToken.NUMBER) {
                            ids.put(block, in.nextInt());
                        } else {
                            in.skipValue();
                        }
                    }
                    in.endObject();
                } else {
                    in.skipValue();
                }
            }
        } catch (IOException | RuntimeException e) {
            System.err.println("Kiln: the game's default block states: " + e);
        }
        for (Map.Entry<String, Integer> e : ids.entrySet()) {
            int id = e.getValue();
            JsonObject properties = id >= 0 && id < states.size() ? states.get(id) : null;
            if (properties != null && !properties.isEmpty()) {
                SortedMap<String, String> values = new TreeMap<>();
                properties.entrySet().forEach(p -> values.put(p.getKey(), p.getValue().getAsString()));
                defaults.put(e.getKey(), values);
            }
        }
        return defaults;
    }
}
