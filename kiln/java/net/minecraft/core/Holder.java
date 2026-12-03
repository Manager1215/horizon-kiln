package net.minecraft.core;

import java.util.Optional;
import java.util.function.Predicate;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;

/** Kiln's stand-in for {@code Holder}: a registry entry, by its key ({@link Reference}) or by itself ({@link Direct}). */
public interface Holder<T> {
    T value();

    Optional<ResourceKey<T>> unwrapKey();

    default boolean is(Identifier id) {
        return unwrapKey().map(k -> k.identifier().equals(id)).orElse(false);
    }

    default boolean is(ResourceKey<T> key) {
        return unwrapKey().map(k -> k == key).orElse(false);
    }

    default boolean is(Predicate<ResourceKey<T>> predicate) {
        return unwrapKey().map(predicate::test).orElse(false);
    }

    default boolean is(Holder<T> other) {
        return other == this || unwrapKey().isPresent() && unwrapKey().equals(other.unwrapKey());
    }

    /**
     * Whether it is in the game's tag {@code tag}, as the game's prepared resources list it (kiln.GameItems): not a
     * world's data packs, nor the content mods' tags. A direct holder is in none.
     */
    default boolean is(net.minecraft.tags.TagKey<T> tag) {
        return unwrapKey().map(k -> kiln.GameItems.inTag(tag.registry().identifier().getPath(), tag.location(),
                k.identifier().toString())).orElse(false);
    }

    /** The game's tags it is in (see {@link #is(net.minecraft.tags.TagKey)}). */
    @SuppressWarnings({"unchecked", "rawtypes"})
    default java.util.stream.Stream<net.minecraft.tags.TagKey<T>> tags() {
        return unwrapKey().map(k -> {
            ResourceKey registry = k.registryKey();
            return kiln.GameItems.tagsOf(k.registry().getPath(), k.identifier().toString()).stream()
                    .map(tag -> (net.minecraft.tags.TagKey<T>) net.minecraft.tags.TagKey.create(registry, tag));
        }).orElse(java.util.stream.Stream.empty());
    }

    default boolean isBound() {
        return true;
    }

    default Kind kind() {
        return unwrapKey().isPresent() ? Kind.REFERENCE : Kind.DIRECT;
    }

    default String getRegisteredName() {
        return unwrapKey().map(k -> k.identifier().toString()).orElse("[unregistered]");
    }

    /** Its value's components, when its value has them (an item's); none otherwise. */
    default net.minecraft.core.component.DataComponentMap components() {
        return value() instanceof net.minecraft.world.item.Item item ? item.components()
                : net.minecraft.core.component.DataComponentMap.EMPTY;
    }

    /** Whether a holder is a registry's entry or a value by itself. */
    enum Kind {
        REFERENCE,
        DIRECT
    }

    static <T> Holder<T> direct(T value) {
        return new Direct<>(value);
    }

    record Direct<T>(T value) implements Holder<T> {
        /** The game's: a holder of {@code value} with its components (Kiln's holders keep the value). */
        public Direct(T value, net.minecraft.core.component.DataComponentMap components) {
            this(value);
        }

        @Override
        public Optional<ResourceKey<T>> unwrapKey() {
            return Optional.empty();
        }
    }

    /**
     * A registry's entry, by its key: vanilla's shape (D-235), open to a mod's own kind (Puzzles Lib's lazy and
     * stand-alone holders extend it), its key and value bound when it is made or later.
     */
    class Reference<T> implements Holder<T> {
        private final Type type;
        private final HolderOwner<T> owner;
        private ResourceKey<T> key;
        private T value;
        private java.util.Collection<net.minecraft.tags.TagKey<T>> tags;
        private net.minecraft.core.component.DataComponentMap components;

        protected Reference(Type type, HolderOwner<T> owner, ResourceKey<T> key, T value) {
            this.type = type;
            this.owner = owner;
            this.key = key;
            this.value = value;
        }

        /** Kiln's own: the entry {@code key} names. */
        public static <T> Reference<T> kiln$of(ResourceKey<T> key, T value) {
            return new Reference<>(Type.STAND_ALONE, null, key, value);
        }

        /** An entry known by its key, its value bound later. */
        public static <T> Reference<T> createStandAlone(HolderOwner<T> owner, ResourceKey<T> key) {
            return new Reference<>(Type.STAND_ALONE, owner, key, null);
        }

        /** An entry its value makes for itself (a block's, an item's), its key bound when it is registered. */
        public static <T> Reference<T> createIntrusive(HolderOwner<T> owner, T value) {
            return new Reference<>(Type.INTRUSIVE, owner, null, value);
        }

        public ResourceKey<T> key() {
            if (key == null) {
                throw new IllegalStateException("Trying to access unbound value '" + value + "' from registry " + owner);
            }
            return key;
        }

        /** Its value; null while unbound (vanilla throws there, Kiln's own entries of the client's level have none). */
        @Override
        public T value() {
            return value;
        }

        @Override
        public Optional<ResourceKey<T>> unwrapKey() {
            return Optional.ofNullable(key);
        }

        @Override
        public boolean isBound() {
            return key != null && value != null;
        }

        @Override
        public boolean areComponentsBound() {
            return components != null;
        }

        @Override
        public boolean canSerializeIn(HolderOwner<T> other) {
            return owner == null || owner.canSerializeIn(other);
        }

        /** The tags it was bound to, else the game's (see {@link Holder#tags}). */
        @Override
        public java.util.stream.Stream<net.minecraft.tags.TagKey<T>> tags() {
            return tags != null ? tags.stream() : Holder.super.tags();
        }

        @Override
        public boolean is(net.minecraft.tags.TagKey<T> tag) {
            return tags != null ? tags.contains(tag) : Holder.super.is(tag);
        }

        @Override
        public net.minecraft.core.component.DataComponentMap components() {
            return components != null ? components : Holder.super.components();
        }

        public void bindKey(ResourceKey<T> key) {
            if (this.key != null && key != this.key) {
                throw new IllegalStateException("Can't change holder key: existing=" + this.key + ", new=" + key);
            }
            this.key = key;
        }

        public void bindValue(T value) {
            if (type == Type.INTRUSIVE && this.value != value) {
                throw new IllegalStateException("Can't change holder " + key + " value: existing=" + this.value
                        + ", new=" + value);
            }
            this.value = value;
        }

        public void bindTags(java.util.Collection<net.minecraft.tags.TagKey<T>> tags) {
            this.tags = java.util.Set.copyOf(tags);
        }

        public void bindComponents(net.minecraft.core.component.DataComponentMap components) {
            this.components = components;
        }

        @Override
        public String toString() {
            return "Reference{" + key + "=" + value + "}";
        }

        public static enum Type {
            STAND_ALONE, INTRUSIVE;
        }
    }
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    default boolean areComponentsBound() { kiln.Missing.called("net.minecraft.core.Holder.areComponentsBound"); return false; }
    default com.mojang.datafixers.util.Either<net.minecraft.resources.ResourceKey<T>, T> unwrap() { kiln.Missing.called("net.minecraft.core.Holder.unwrap"); return null; }
    default boolean canSerializeIn(net.minecraft.core.HolderOwner<T> p0) { kiln.Missing.called("net.minecraft.core.Holder.canSerializeIn"); return false; }
    static <T> net.minecraft.core.Holder<T> direct(T p0, net.minecraft.core.component.DataComponentMap p1) { kiln.Missing.called("net.minecraft.core.Holder.direct"); return kiln.Constants.nothing(net.minecraft.core.Holder.class); }
    // End of what tools/kiln-stubs.py generated.
}
