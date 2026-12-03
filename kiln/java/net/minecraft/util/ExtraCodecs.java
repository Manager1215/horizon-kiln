package net.minecraft.util;

import com.google.common.collect.ImmutableMultimap;
import com.mojang.authlib.GameProfile;
import com.mojang.authlib.properties.Property;
import com.mojang.authlib.properties.PropertyMap;
import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.UUIDUtil;

/** Kiln's stand-in for {@code ExtraCodecs}: the game's codecs beyond DataFixerUpper's, as mods' codecs use them. */
public class ExtraCodecs {
    /** An int above 0. */
    public static final Codec<Integer> POSITIVE_INT = intAbove(0);
    /** An int of 0 or more. */
    public static final Codec<Integer> NON_NEGATIVE_INT = intAbove(-1);
    /** A float of 0 or more (D-343). */
    public static final Codec<Float> NON_NEGATIVE_FLOAT = floatAbove(0.0F, true);
    /** A float above 0 (D-343). */
    public static final Codec<Float> POSITIVE_FLOAT = floatAbove(0.0F, false);
    /** A colour as {@code #rrggbb} (D-343). */
    public static final Codec<Integer> STRING_RGB_COLOR = Codec.STRING.comapFlatMap(text -> {
        if (!text.startsWith("#") || text.length() != 7) {
            return DataResult.error(() -> "Not a colour as #rrggbb: " + text);
        }
        try {
            return DataResult.success(Integer.parseInt(text.substring(1), 16));
        } catch (NumberFormatException e) {
            return DataResult.error(() -> "Not a colour as #rrggbb: " + text);
        }
    }, color -> String.format(java.util.Locale.ROOT, "#%06X", color & 0xFFFFFF));

    /** An int from {@code min} to {@code max}, both included, as the game's (D-343). */
    public static Codec<Integer> intRange(int min, int max) {
        return Codec.INT.validate(value -> value >= min && value <= max ? DataResult.success(value)
                : DataResult.error(() -> "Value must be within range [" + min + ";" + max + "]: " + value));
    }

    /** A float from {@code min} to {@code max}, both included, as the game's (D-343). */
    public static Codec<Float> floatRange(float min, float max) {
        return Codec.FLOAT.validate(value -> value >= min && value <= max ? DataResult.success(value)
                : DataResult.error(() -> "Value must be within range [" + min + ";" + max + "]: " + value));
    }

    private static Codec<Float> floatAbove(float bound, boolean orEqual) {
        return Codec.FLOAT.validate(value -> value > bound || orEqual && value == bound ? DataResult.success(value)
                : DataResult.error(() -> "Value must be " + (orEqual ? "non-negative" : "positive") + ": " + value));
    }

    /** One element or a list of them; a single element is written alone, as the game's (D-343). */
    public static <E> Codec<List<E>> compactListCodec(Codec<E> element) {
        return Codec.either(element.listOf(), element).xmap(either -> either.map(list -> list, List::of),
                list -> list.size() == 1 ? Either.right(list.get(0)) : Either.left(list));
    }

    public static final int MAX_PROPERTY_NAME_LENGTH = 64;
    public static final int MAX_PROPERTY_VALUE_LENGTH = 32767;
    public static final int MAX_PROPERTY_SIGNATURE_LENGTH = 1024;
    private static final Codec<Property> PROPERTY = RecordCodecBuilder.create(i -> i.group(
            Codec.sizeLimitedString(MAX_PROPERTY_NAME_LENGTH).fieldOf("name").forGetter(Property::name),
            Codec.sizeLimitedString(MAX_PROPERTY_VALUE_LENGTH).fieldOf("value").forGetter(Property::value),
            Codec.sizeLimitedString(MAX_PROPERTY_SIGNATURE_LENGTH).optionalFieldOf("signature")
                    .forGetter(p -> Optional.ofNullable(p.signature())))
            .apply(i, (name, value, signature) -> new Property(name, value, signature.orElse(null))));
    /**
     * A profile's properties: saved as a list of {@code name}, {@code value} and {@code signature}; read from that or
     * from a map of each name to its values (unsigned).
     */
    public static final Codec<PropertyMap> PROPERTY_MAP = Codec.either(
            Codec.unboundedMap(Codec.STRING, Codec.STRING.listOf()), PROPERTY.listOf())
            .xmap(either -> {
                ImmutableMultimap.Builder<String, Property> properties = ImmutableMultimap.builder();
                either.ifLeft(map -> map.forEach((name, values) -> values.forEach(
                        value -> properties.put(name, new Property(name, value)))))
                        .ifRight(list -> list.forEach(p -> properties.put(p.name(), p)));
                return new PropertyMap(properties.build());
            }, map -> Either.<Map<String, List<String>>, List<Property>>right(List.copyOf(map.values())));
    /** A player's name: at most 16 characters, none of them a space or a control character. */
    public static final Codec<String> PLAYER_NAME = Codec.string(0, 16).validate(name -> StringUtil.isValidPlayerName(name)
            ? DataResult.success(name)
            : DataResult.error(() -> "Player name contained disallowed characters: '" + name + "'"));
    /** A whole profile as the game saves it: its id, its name and its properties. */
    public static final MapCodec<GameProfile> STORED_GAME_PROFILE = RecordCodecBuilder.mapCodec(i -> i.group(
            UUIDUtil.CODEC.fieldOf("id").forGetter(GameProfile::id),
            PLAYER_NAME.fieldOf("name").forGetter(GameProfile::name),
            PROPERTY_MAP.optionalFieldOf("properties", PropertyMap.EMPTY).forGetter(GameProfile::properties))
            .apply(i, GameProfile::new));

    public ExtraCodecs() {}

    private static Codec<Integer> intAbove(int bound) {
        return Codec.INT.validate(value -> value > bound ? DataResult.success(value)
                : DataResult.error(() -> "Value must be above " + bound + ": " + value));
    }

    /** Ids and values a codec maps between, filled after it is made (as registries are). */
    public static class LateBoundIdMapper<I, V> {
        private final Map<I, V> byId = new HashMap<>();
        private final Map<V, I> byValue = new HashMap<>();

        public LateBoundIdMapper() {}

        public LateBoundIdMapper<I, V> put(I id, V value) {
            byId.put(id, value);
            byValue.put(value, id);
            return this;
        }

        public Codec<V> codec(Codec<I> ids) {
            return ids.comapFlatMap(id -> byId.containsKey(id) ? DataResult.success(byId.get(id))
                    : DataResult.error(() -> "unknown " + id), byValue::get);
        }
    }

    /**
     * The game's: {@code compressed} where the format compresses maps (the network's), {@code normal} elsewhere (a
     * file's, as Balm's configs read theirs: D-327).
     */
    public static <E> com.mojang.serialization.Codec<E> orCompressed(com.mojang.serialization.Codec<E> normal,
            com.mojang.serialization.Codec<E> compressed) {
        return new com.mojang.serialization.Codec<E>() {
            @Override
            public <T> com.mojang.serialization.DataResult<T> encode(E input, com.mojang.serialization.DynamicOps<T> ops,
                    T prefix) {
                return (ops.compressMaps() ? compressed : normal).encode(input, ops, prefix);
            }

            @Override
            public <T> com.mojang.serialization.DataResult<com.mojang.datafixers.util.Pair<E, T>> decode(
                    com.mojang.serialization.DynamicOps<T> ops, T input) {
                return (ops.compressMaps() ? compressed : normal).decode(ops, input);
            }

            @Override
            public String toString() {
                return normal + " or compressed " + compressed;
            }
        };
    }

    /** A list of at least one entry. */
    public static <T> Codec<List<T>> nonEmptyList(Codec<List<T>> codec) {
        return codec.validate(list -> list.isEmpty()
                ? com.mojang.serialization.DataResult.error(() -> "List must have contents")
                : com.mojang.serialization.DataResult.success(list));
    }

    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    /** Any JSON, in any {@code DynamicOps}. */
    public static final com.mojang.serialization.Codec<com.google.gson.JsonElement> JSON = com.mojang.serialization.Codec.PASSTHROUGH.xmap(
            dynamic -> dynamic.convert(com.mojang.serialization.JsonOps.INSTANCE).getValue(),
            json -> new com.mojang.serialization.Dynamic<>(com.mojang.serialization.JsonOps.INSTANCE, json));
    public static final com.mojang.serialization.Codec<org.joml.Vector2fc> VECTOR2F = kiln.Constants.codec("net.minecraft.util.ExtraCodecs.VECTOR2F");
    public static final com.mojang.serialization.Codec<org.joml.Vector3fc> VECTOR3F = kiln.Constants.codec("net.minecraft.util.ExtraCodecs.VECTOR3F");
    public static final com.mojang.serialization.Codec<org.joml.Vector3ic> VECTOR3I = kiln.Constants.codec("net.minecraft.util.ExtraCodecs.VECTOR3I");
    public static final com.mojang.serialization.Codec<org.joml.Vector4fc> VECTOR4F = kiln.Constants.codec("net.minecraft.util.ExtraCodecs.VECTOR4F");
    public static final com.mojang.serialization.Codec<java.lang.Integer> RGB_COLOR_CODEC = kiln.Constants.codec("net.minecraft.util.ExtraCodecs.RGB_COLOR_CODEC");
    public static final com.mojang.serialization.Codec<java.lang.Integer> ARGB_COLOR_CODEC = kiln.Constants.codec("net.minecraft.util.ExtraCodecs.ARGB_COLOR_CODEC");
    public static final com.mojang.serialization.Codec<java.lang.Integer> STRING_ARGB_COLOR = kiln.Constants.codec("net.minecraft.util.ExtraCodecs.STRING_ARGB_COLOR");
    public static final com.mojang.serialization.Codec<java.util.regex.Pattern> PATTERN = kiln.Constants.codec("net.minecraft.util.ExtraCodecs.PATTERN");
    public static final com.mojang.serialization.Codec<java.lang.String> NON_EMPTY_STRING = kiln.Constants.codec("net.minecraft.util.ExtraCodecs.NON_EMPTY_STRING");
    public static <E> com.mojang.serialization.Codec<E> idResolverCodec(java.util.function.ToIntFunction<E> p0, java.util.function.IntFunction<E> p1, int p2) { kiln.Missing.called("net.minecraft.util.ExtraCodecs.idResolverCodec"); return kiln.Constants.codec("net.minecraft.util.ExtraCodecs.idResolverCodec"); }
    public static <I, E> com.mojang.serialization.Codec<E> idResolverCodec(com.mojang.serialization.Codec<I> p0, java.util.function.Function<I, E> p1, java.util.function.Function<E, I> p2) { kiln.Missing.called("net.minecraft.util.ExtraCodecs.idResolverCodec"); return kiln.Constants.codec("net.minecraft.util.ExtraCodecs.idResolverCodec"); }
    public static <E> com.mojang.serialization.Codec<E> overrideLifecycle(com.mojang.serialization.Codec<E> p0, java.util.function.Function<E, com.mojang.serialization.Lifecycle> p1) { kiln.Missing.called("net.minecraft.util.ExtraCodecs.overrideLifecycle"); return kiln.Constants.codec("net.minecraft.util.ExtraCodecs.overrideLifecycle"); }
    public static <T> com.mojang.serialization.Codec<net.minecraft.core.HolderSet<T>> nonEmptyHolderSet(com.mojang.serialization.Codec<net.minecraft.core.HolderSet<T>> p0) { kiln.Missing.called("net.minecraft.util.ExtraCodecs.nonEmptyHolderSet"); return kiln.Constants.codec("net.minecraft.util.ExtraCodecs.nonEmptyHolderSet"); }
    public static <E, L extends java.util.Collection<E>, T> java.util.function.Function<L, com.mojang.serialization.DataResult<L>> ensureHomogenous(java.util.function.Function<E, T> p0) { kiln.Missing.called("net.minecraft.util.ExtraCodecs.ensureHomogenous"); return kiln.Constants.nothing(java.util.function.Function.class); }
    public static record TagOrElementLocation(net.minecraft.resources.Identifier id, boolean tag) {
        public java.lang.String toString() { kiln.Missing.called("net.minecraft.util.ExtraCodecs.TagOrElementLocation.toString"); return kiln.Constants.stringOf(this); }
    }
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    public static <P, I> com.mojang.serialization.Codec<I> intervalCodec(com.mojang.serialization.Codec<P> p0, java.lang.String p1, java.lang.String p2, java.util.function.BiFunction<P, P, com.mojang.serialization.DataResult<I>> p3, java.util.function.Function<I, P> p4, java.util.function.Function<I, P> p5) { kiln.Missing.called("net.minecraft.util.ExtraCodecs.intervalCodec"); return kiln.Constants.codec("net.minecraft.util.ExtraCodecs.intervalCodec"); }
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    public static final com.mojang.serialization.Codec<java.lang.Integer> UNSIGNED_BYTE = kiln.Constants.codec("net.minecraft.util.ExtraCodecs.UNSIGNED_BYTE");
    // End of what tools/kiln-stubs.py generated.
}
