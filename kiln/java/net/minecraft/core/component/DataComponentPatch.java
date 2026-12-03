package net.minecraft.core.component;

import com.google.gson.JsonElement;
import com.mojang.serialization.Codec;
import com.mojang.serialization.Dynamic;
import com.mojang.serialization.JsonOps;
import java.util.Collections;
import java.util.Map;
import java.util.TreeMap;

/**
 * Kiln's stand-in for {@code DataComponentPatch}: changes to an item's components, as the game saves them (a recipe's
 * result's {@code components}: {@code {"minecraft:potion_contents": {...}}}), by component id. A removal
 * ({@code "!minecraft:food"}) is kept by its name and changes nothing in Kiln's stacks.
 */
public final class DataComponentPatch {
    public static final DataComponentPatch EMPTY = new DataComponentPatch(Map.of());
    private static final Codec<DataComponentPatch> READ = Codec.unboundedMap(Codec.STRING, Codec.PASSTHROUGH).xmap(
            map -> {
                Map<String, JsonElement> saved = new TreeMap<>();
                map.forEach((k, v) -> saved.put(k.contains(":") || k.startsWith("!") ? k : "minecraft:" + k,
                        v.convert(JsonOps.INSTANCE).getValue()));
                return kiln$of(saved);
            },
            patch -> {
                Map<String, Dynamic<?>> out = new TreeMap<>();
                patch.saved.forEach((k, v) -> out.put(k, new Dynamic<>(JsonOps.INSTANCE, v)));
                return out;
            });
    /**
     * As the game writes one: component ids to their saved values. A component Kiln knows the type of is written
     * through its type's codec (D-251): from the saved JSON alone a number's type is lost, and {@code repair_cost} 7
     * came out as the byte {@code 7b} where the game writes the int 7.
     */
    public static final Codec<DataComponentPatch> CODEC = Codec.of(new com.mojang.serialization.Encoder<>() {
        @Override
        public <T> com.mojang.serialization.DataResult<T> encode(DataComponentPatch patch,
                com.mojang.serialization.DynamicOps<T> ops, T prefix) {
            com.mojang.serialization.RecordBuilder<T> map = ops.mapBuilder();
            patch.saved.forEach((k, v) -> map.add(ops.createString(k), typed(k, v, ops)));
            return map.build(prefix);
        }

        @Override
        public String toString() {
            return "DataComponentPatch";
        }
    }, READ);

    @SuppressWarnings("unchecked")
    private static <T, V> T typed(String id, JsonElement saved, com.mojang.serialization.DynamicOps<T> ops) {
        net.minecraft.resources.Identifier key = id.startsWith("!") ? null
                : net.minecraft.resources.Identifier.tryParse(id);
        DataComponentType<V> type = key == null ? null
                : (DataComponentType<V>) net.minecraft.core.registries.BuiltInRegistries.DATA_COMPONENT_TYPE
                        .getValue(key);
        if (type != null && type.codec() != null) {
            com.mojang.serialization.DynamicOps<JsonElement> json =
                    ops instanceof net.minecraft.resources.RegistryOps<T> registry
                            ? registry.withParent(JsonOps.INSTANCE) : JsonOps.INSTANCE;
            java.util.Optional<T> out = type.codec().parse(json, saved)
                    .flatMap(value -> type.codec().encodeStart(ops, value)).result();
            if (out.isPresent()) {
                return out.get();
            }
        }
        return new Dynamic<>(JsonOps.INSTANCE, saved).convert(ops).getValue();
    }

    private final Map<String, JsonElement> saved;

    private DataComponentPatch(Map<String, JsonElement> saved) {
        this.saved = saved;
    }

    /** Kiln's own: a patch of these saved components, by id. */
    public static DataComponentPatch kiln$of(Map<String, JsonElement> saved) {
        return saved.isEmpty() ? EMPTY : new DataComponentPatch(Collections.unmodifiableMap(new TreeMap<>(saved)));
    }

    /** Kiln's own: the saved components, by id ({@code minecraft:potion_contents}; a removal starts with "!"). */
    public Map<String, JsonElement> kiln$saved() {
        return saved;
    }

    public static Builder builder() {
        return new Builder();
    }

    public boolean isEmpty() {
        return saved.isEmpty();
    }

    public int size() {
        return saved.size();
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof DataComponentPatch other && saved.equals(other.saved);
    }

    @Override
    public int hashCode() {
        return saved.hashCode();
    }

    @Override
    public String toString() {
        return saved.toString();
    }

    /** How a patch is made: components set (through their types' codecs) or removed. */
    public static final class Builder {
        private final Map<String, JsonElement> saved = new TreeMap<>();

        public <T> Builder set(DataComponentType<T> type, T value) {
            net.minecraft.resources.Identifier id =
                    net.minecraft.core.registries.BuiltInRegistries.DATA_COMPONENT_TYPE.getKey(type);
            if (id != null && type.codec() != null) {
                type.codec().encodeStart(JsonOps.INSTANCE, value).result()
                        .ifPresent(json -> saved.put(id.toString(), json));
            }
            return this;
        }

        public <T> Builder remove(DataComponentType<T> type) {
            net.minecraft.resources.Identifier id =
                    net.minecraft.core.registries.BuiltInRegistries.DATA_COMPONENT_TYPE.getKey(type);
            if (id != null) {
                saved.remove(id.toString());
                saved.put("!" + id, new com.google.gson.JsonObject());
            }
            return this;
        }

        public DataComponentPatch build() {
            return kiln$of(saved);
        }
        // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
        public <T> net.minecraft.core.component.DataComponentPatch.Builder set(net.minecraft.core.component.TypedDataComponent<T> p0) { kiln.Missing.called("net.minecraft.core.component.DataComponentPatch.Builder.set"); return this; }
        public <T> net.minecraft.core.component.DataComponentPatch.Builder set(java.lang.Iterable<net.minecraft.core.component.TypedDataComponent<?>> p0) { kiln.Missing.called("net.minecraft.core.component.DataComponentPatch.Builder.set"); return this; }
        // End of what tools/kiln-stubs.py generated.
    }
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    public static final net.minecraft.network.codec.StreamCodec<net.minecraft.network.RegistryFriendlyByteBuf, net.minecraft.core.component.DataComponentPatch> STREAM_CODEC = kiln.Constants.streamCodec("net.minecraft.core.component.DataComponentPatch.STREAM_CODEC");
    public it.unimi.dsi.fastutil.objects.Reference2ObjectMap<net.minecraft.core.component.DataComponentType<?>, java.lang.Object> map;
    public <T> T get(net.minecraft.core.component.DataComponentGetter p0, net.minecraft.core.component.DataComponentType<? extends T> p1) { kiln.Missing.called("net.minecraft.core.component.DataComponentPatch.get"); return null; }
    public net.minecraft.core.component.DataComponentPatch forget(java.util.function.Predicate<net.minecraft.core.component.DataComponentType<?>> p0) { kiln.Missing.called("net.minecraft.core.component.DataComponentPatch.forget"); return this; }
    public net.minecraft.core.component.DataComponentPatch.SplitResult split() { kiln.Missing.called("net.minecraft.core.component.DataComponentPatch.split"); return null; }
    public static record SplitResult(net.minecraft.core.component.DataComponentMap added, java.util.Set<net.minecraft.core.component.DataComponentType<?>> removed) {
    }
    // End of what tools/kiln-stubs.py generated.
}
