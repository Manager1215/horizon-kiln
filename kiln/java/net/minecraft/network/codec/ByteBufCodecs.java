package net.minecraft.network.codec;

import io.netty.buffer.ByteBuf;
import java.nio.charset.StandardCharsets;

/** Kiln's stand-in for {@code ByteBufCodecs}: the network codecs of plain values, as the game writes them. */
public interface ByteBufCodecs {
    StreamCodec<ByteBuf, Boolean> BOOL = StreamCodec.of(ByteBuf::writeBoolean, ByteBuf::readBoolean);
    StreamCodec<ByteBuf, Byte> BYTE = StreamCodec.of((b, v) -> b.writeByte(v), ByteBuf::readByte);
    StreamCodec<ByteBuf, Short> SHORT = StreamCodec.of((b, v) -> b.writeShort(v), ByteBuf::readShort);
    StreamCodec<ByteBuf, Integer> INT = StreamCodec.of(ByteBuf::writeInt, ByteBuf::readInt);
    StreamCodec<ByteBuf, Long> LONG = StreamCodec.of(ByteBuf::writeLong, ByteBuf::readLong);
    StreamCodec<ByteBuf, Float> FLOAT = StreamCodec.of(ByteBuf::writeFloat, ByteBuf::readFloat);
    StreamCodec<ByteBuf, Double> DOUBLE = StreamCodec.of(ByteBuf::writeDouble, ByteBuf::readDouble);
    StreamCodec<ByteBuf, Integer> VAR_INT = StreamCodec.of((b, v) -> writeVarLong(b, v & 0xFFFFFFFFL),
            b -> (int) readVarLong(b));
    StreamCodec<ByteBuf, Long> VAR_LONG = StreamCodec.of(ByteBufCodecs::writeVarLong, ByteBufCodecs::readVarLong);
    /** A byte array: its length as a var-int, then its bytes (REI's display sync writes its displays so, D-234). */
    StreamCodec<ByteBuf, byte[]> BYTE_ARRAY = StreamCodec.of((b, v) -> {
        writeVarLong(b, v.length);
        b.writeBytes(v);
    }, b -> {
        long length = readVarLong(b);
        if (length < 0 || length > b.readableBytes()) {
            throw new IllegalStateException(length + " bytes, more than the " + b.readableBytes() + " left");
        }
        byte[] bytes = new byte[(int) length];
        b.readBytes(bytes);
        return bytes;
    });
    /** {@link #BYTE_ARRAY} with a longest length, as vanilla's {@code byteArray(maxSize)} (Pandorical's payloads, D-270). */
    static StreamCodec<ByteBuf, byte[]> byteArray(int maxSize) {
        return StreamCodec.of((b, v) -> {
            if (v.length > maxSize) {
                throw new IllegalArgumentException("ByteArray with size " + v.length + " is bigger than allowed " + maxSize);
            }
            BYTE_ARRAY.encode(b, v);
        }, b -> {
            long length = readVarLong(b);
            if (length > maxSize) {
                throw new IllegalStateException("ByteArray with size " + length + " is bigger than allowed " + maxSize);
            }
            b.readerIndex(b.readerIndex() - varLongSize(length));
            return BYTE_ARRAY.decode(b);
        });
    }

    private static int varLongSize(long value) {
        int size = 1;
        while ((value & ~0x7FL) != 0) {
            size++;
            value >>>= 7;
        }
        return size;
    }

    /** A value by its id, as a var-int (an enum by its ordinal, REI's display sync's kind, D-234). */
    static <T> StreamCodec<ByteBuf, T> idMapper(java.util.function.IntFunction<T> byId, java.util.function.ToIntFunction<T> toId) {
        return StreamCodec.of((b, v) -> writeVarLong(b, toId.applyAsInt(v) & 0xFFFFFFFFL), b -> byId.apply((int) readVarLong(b)));
    }

    StreamCodec<ByteBuf, String> STRING_UTF8 = StreamCodec.of((b, v) -> {
        byte[] bytes = v.getBytes(StandardCharsets.UTF_8);
        writeVarLong(b, bytes.length);
        b.writeBytes(bytes);
    }, b -> {
        byte[] bytes = new byte[(int) readVarLong(b)];
        b.readBytes(bytes);
        return new String(bytes, StandardCharsets.UTF_8);
    });

    /** A compound as its SNBT text: Kiln's network codecs only need to round-trip, nothing goes to a real server. */
    StreamCodec<ByteBuf, net.minecraft.nbt.CompoundTag> COMPOUND_TAG = STRING_UTF8.map(
            net.minecraft.nbt.TagParser::parseCompoundFully, net.minecraft.nbt.CompoundTag::toString);

    /**
     * A value by its codec, as NBT (D-321): the game writes the tag in binary; Kiln writes it as SNBT inside a compound
     * ({@link #COMPOUND_TAG}), which round-trips between Kiln's own sides (Carry On's carried block, synced to the
     * client, goes through it).
     */
    static <T> StreamCodec<ByteBuf, T> fromCodec(com.mojang.serialization.Codec<T> codec) {
        return kiln$byCodec(codec, buffer -> net.minecraft.nbt.NbtOps.INSTANCE);
    }

    /** The same, with the buffer's registries for what the codec names of them (items, blocks). */
    static <T> StreamCodec<net.minecraft.network.RegistryFriendlyByteBuf, T> fromCodecWithRegistries(
            com.mojang.serialization.Codec<T> codec) {
        return kiln$byCodec(codec, buffer -> buffer.registryAccess() == null ? net.minecraft.nbt.NbtOps.INSTANCE
                : net.minecraft.resources.RegistryOps.create(net.minecraft.nbt.NbtOps.INSTANCE, buffer.registryAccess()));
    }

    private static <B extends ByteBuf, T> StreamCodec<B, T> kiln$byCodec(com.mojang.serialization.Codec<T> codec,
            java.util.function.Function<B, com.mojang.serialization.DynamicOps<net.minecraft.nbt.Tag>> ops) {
        return StreamCodec.of((buffer, value) -> {
            net.minecraft.nbt.Tag tag = codec.encodeStart(ops.apply(buffer), value)
                    .getOrThrow(why -> new io.netty.handler.codec.EncoderException("Failed to encode: " + why + " " + value));
            net.minecraft.nbt.CompoundTag holder = new net.minecraft.nbt.CompoundTag();
            holder.put("v", tag);
            COMPOUND_TAG.encode(buffer, holder);
        }, buffer -> {
            net.minecraft.nbt.Tag tag = COMPOUND_TAG.decode(buffer).get("v");
            return codec.parse(ops.apply(buffer), tag)
                    .getOrThrow(why -> new io.netty.handler.codec.DecoderException("Failed to decode: " + why + " " + tag));
        });
    }

    static <B extends ByteBuf, V> StreamCodec<B, java.util.Optional<V>> optional(StreamCodec<? super B, V> codec) {
        return StreamCodec.of((buffer, value) -> {
            buffer.writeBoolean(value.isPresent());
            value.ifPresent(v -> codec.encode(buffer, v));
        }, buffer -> buffer.readBoolean() ? java.util.Optional.of(codec.decode(buffer)) : java.util.Optional.empty());
    }

    static <B extends ByteBuf, V> StreamCodec.CodecOperation<B, V, java.util.List<V>> list() {
        return list(Integer.MAX_VALUE);
    }

    static <B extends ByteBuf, V> StreamCodec.CodecOperation<B, V, java.util.List<V>> list(int max) {
        return codec -> collection(java.util.ArrayList::new, codec, max);
    }

    static <B extends ByteBuf, V, C extends java.util.Collection<V>> StreamCodec<B, C> collection(
            java.util.function.IntFunction<C> make, StreamCodec<? super B, V> codec, int max) {
        return StreamCodec.of((buffer, values) -> {
            writeVarLong(buffer, values.size());
            values.forEach(v -> codec.encode(buffer, v));
        }, buffer -> {
            int n = (int) readVarLong(buffer);
            if (n > max) {
                throw new IllegalStateException(n + " elements, more than " + max);
            }
            C values = make.apply(n);
            for (int i = 0; i < n; i++) {
                values.add(codec.decode(buffer));
            }
            return values;
        });
    }

    static <B extends ByteBuf, K, V, M extends java.util.Map<K, V>> StreamCodec<B, M> map(
            java.util.function.IntFunction<? extends M> make, StreamCodec<? super B, K> keys,
            StreamCodec<? super B, V> values) {
        return StreamCodec.of((buffer, map) -> {
            writeVarLong(buffer, map.size());
            map.forEach((k, v) -> {
                keys.encode(buffer, k);
                values.encode(buffer, v);
            });
        }, buffer -> {
            int n = (int) readVarLong(buffer);
            M map = make.apply(n);
            for (int i = 0; i < n; i++) {
                map.put(keys.decode(buffer), values.decode(buffer));
            }
            return map;
        });
    }

    /** The same, at most {@code max} entries (a longer map is refused, as the game's is). */
    static <B extends ByteBuf, K, V, M extends java.util.Map<K, V>> StreamCodec<B, M> map(
            java.util.function.IntFunction<? extends M> make, StreamCodec<? super B, K> keys,
            StreamCodec<? super B, V> values, int max) {
        StreamCodec<B, M> any = map(make, keys, values);
        return StreamCodec.of((buffer, map) -> {
            if (map.size() > max) {
                throw new IllegalArgumentException(map.size() + " elements exceeded max size of: " + max);
            }
            any.encode(buffer, map);
        }, any::decode);
    }

    /**
     * A registry's entry or a value of its own (the game's {@code holder}): a registered one by its id, another by the
     * direct codec.
     */
    static <T> StreamCodec<net.minecraft.network.RegistryFriendlyByteBuf, net.minecraft.core.Holder<T>> holder(
            net.minecraft.resources.ResourceKey<? extends net.minecraft.core.Registry<T>> key,
            StreamCodec<? super net.minecraft.network.RegistryFriendlyByteBuf, T> direct) {
        StreamCodec<net.minecraft.network.RegistryFriendlyByteBuf, net.minecraft.core.Holder<T>> byId = holderRegistry(key);
        return StreamCodec.of((buffer, holder) -> {
            boolean registered = holder.unwrapKey().isPresent();
            buffer.writeBoolean(registered);
            if (registered) {
                byId.encode(buffer, holder);
            } else {
                direct.encode(buffer, holder.value());
            }
        }, buffer -> buffer.readBoolean() ? byId.decode(buffer) : net.minecraft.core.Holder.direct(direct.decode(buffer)));
    }

    /** A registry's entry by its id: the registry Kiln has under that key ({@code BuiltInRegistries}). */
    static <T> StreamCodec<net.minecraft.network.RegistryFriendlyByteBuf, net.minecraft.core.Holder<T>> holderRegistry(
            net.minecraft.resources.ResourceKey<? extends net.minecraft.core.Registry<T>> key) {
        return StreamCodec.of(
                (buffer, holder) -> STRING_UTF8.encode(buffer, holder.unwrapKey().orElseThrow().identifier().toString()),
                buffer -> kiln.Registries.holder(key, net.minecraft.resources.Identifier.parse(STRING_UTF8.decode(buffer))));
    }

    /** Seven bits a byte, the high bit saying more follow. */
    private static void writeVarLong(ByteBuf buffer, long value) {
        while ((value & ~0x7FL) != 0) {
            buffer.writeByte((int) (value & 0x7F) | 0x80);
            value >>>= 7;
        }
        buffer.writeByte((int) value);
    }

    private static long readVarLong(ByteBuf buffer) {
        long value = 0;
        for (int shift = 0; shift < 70; shift += 7) {
            byte b = buffer.readByte();
            value |= (long) (b & 0x7F) << shift;
            if ((b & 0x80) == 0) {
                return value;
            }
        }
        throw new IllegalStateException("a VarLong too long");
    }
    static <B extends ByteBuf, V, C extends java.util.Collection<V>> StreamCodec<B, C> collection(
            java.util.function.IntFunction<C> factory, StreamCodec<? super B, V> codec) {
        return collection(factory, codec, Integer.MAX_VALUE);
    }

    static <B extends ByteBuf, V, C extends java.util.Collection<V>> StreamCodec.CodecOperation<B, V, C> collection(
            java.util.function.IntFunction<C> factory) {
        return codec -> collection(factory, codec, Integer.MAX_VALUE);
    }

    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    public static final net.minecraft.network.codec.StreamCodec<io.netty.buffer.ByteBuf, long[]> LONG_ARRAY = kiln.Constants.streamCodec("net.minecraft.network.codec.ByteBufCodecs.LONG_ARRAY");
    public static final net.minecraft.network.codec.StreamCodec<io.netty.buffer.ByteBuf, net.minecraft.nbt.Tag> TAG = kiln.Constants.streamCodec("net.minecraft.network.codec.ByteBufCodecs.TAG");
    public static final net.minecraft.network.codec.StreamCodec<io.netty.buffer.ByteBuf, net.minecraft.nbt.Tag> TRUSTED_TAG = kiln.Constants.streamCodec("net.minecraft.network.codec.ByteBufCodecs.TRUSTED_TAG");
    public static final net.minecraft.network.codec.StreamCodec<io.netty.buffer.ByteBuf, java.util.Optional<net.minecraft.nbt.CompoundTag>> OPTIONAL_COMPOUND_TAG = kiln.Constants.streamCodec("net.minecraft.network.codec.ByteBufCodecs.OPTIONAL_COMPOUND_TAG");
    public static final net.minecraft.network.codec.StreamCodec<io.netty.buffer.ByteBuf, org.joml.Vector3fc> VECTOR3F = kiln.Constants.streamCodec("net.minecraft.network.codec.ByteBufCodecs.VECTOR3F");
    public static final net.minecraft.network.codec.StreamCodec<io.netty.buffer.ByteBuf, com.mojang.authlib.GameProfile> GAME_PROFILE = kiln.Constants.streamCodec("net.minecraft.network.codec.ByteBufCodecs.GAME_PROFILE");
    /** A string of at most {@code max} characters, as {@link #STRING_UTF8} writes it (Kiln checks no length). */
    static net.minecraft.network.codec.StreamCodec<io.netty.buffer.ByteBuf, java.lang.String> stringUtf8(int max) {
        return STRING_UTF8;
    }
    static net.minecraft.network.codec.StreamCodec<io.netty.buffer.ByteBuf, net.minecraft.nbt.Tag> tagCodec(java.util.function.Supplier<net.minecraft.nbt.NbtAccounter> p0) { kiln.Missing.called("net.minecraft.network.codec.ByteBufCodecs.tagCodec"); return kiln.Constants.nothing(net.minecraft.network.codec.StreamCodec.class); }
    static <B extends io.netty.buffer.ByteBuf, L, R> net.minecraft.network.codec.StreamCodec<B, com.mojang.datafixers.util.Either<L, R>> either(net.minecraft.network.codec.StreamCodec<? super B, L> p0, net.minecraft.network.codec.StreamCodec<? super B, R> p1) { kiln.Missing.called("net.minecraft.network.codec.ByteBufCodecs.either"); return kiln.Constants.nothing(net.minecraft.network.codec.StreamCodec.class); }
    static <T> net.minecraft.network.codec.StreamCodec<io.netty.buffer.ByteBuf, T> idMapper(net.minecraft.core.IdMap<T> p0) { kiln.Missing.called("net.minecraft.network.codec.ByteBufCodecs.idMapper"); return kiln.Constants.nothing(net.minecraft.network.codec.StreamCodec.class); }
    static <T> net.minecraft.network.codec.StreamCodec<net.minecraft.network.RegistryFriendlyByteBuf, T> registry(net.minecraft.resources.ResourceKey<? extends net.minecraft.core.Registry<T>> p0) { kiln.Missing.called("net.minecraft.network.codec.ByteBufCodecs.registry"); return kiln.Constants.nothing(net.minecraft.network.codec.StreamCodec.class); }
    static <T> net.minecraft.network.codec.StreamCodec<net.minecraft.network.RegistryFriendlyByteBuf, net.minecraft.core.HolderSet<T>> holderSet(net.minecraft.resources.ResourceKey<? extends net.minecraft.core.Registry<T>> p0) { kiln.Missing.called("net.minecraft.network.codec.ByteBufCodecs.holderSet"); return kiln.Constants.nothing(net.minecraft.network.codec.StreamCodec.class); }
    static net.minecraft.network.codec.StreamCodec<io.netty.buffer.ByteBuf, com.google.gson.JsonElement> lenientJson(int p0) { kiln.Missing.called("net.minecraft.network.codec.ByteBufCodecs.lenientJson"); return kiln.Constants.nothing(net.minecraft.network.codec.StreamCodec.class); }
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
}
