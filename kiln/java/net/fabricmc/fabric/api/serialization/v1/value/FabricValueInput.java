// Kiln's stand-in for a Fabric API interface the Fabric API injects into a game class (D-346): its names and
// signatures, with simple bodies where Kiln can give the behaviour.

package net.fabricmc.fabric.api.serialization.v1.value;

import com.mojang.serialization.Codec;
import java.util.Collection;
import java.util.Optional;
import net.minecraft.world.level.storage.ValueInput;

/** What the Fabric API adds to the game's ValueInput: whether a key is there, and long and byte arrays. */
public interface FabricValueInput {
    /** The keys there: Kiln's inputs don't list theirs. */
    default Collection<String> keySet() {
        kiln.Missing.called("net.fabricmc.fabric.api.serialization.v1.value.FabricValueInput.keySet");
        return java.util.List.of();
    }

    /** Whether there is a value at {@code key}, whatever it is. */
    default boolean contains(String key) {
        return ((ValueInput) this).read(key, Codec.PASSTHROUGH).isPresent();
    }

    default Optional<long[]> getOptionalLongArray(String key) {
        return ((ValueInput) this).read(key, Codec.LONG_STREAM).map(java.util.stream.LongStream::toArray);
    }

    default Optional<byte[]> getOptionalByteArray(String key) {
        return ((ValueInput) this).read(key, Codec.BYTE_BUFFER).map(buffer -> {
            byte[] bytes = new byte[buffer.remaining()];
            buffer.duplicate().get(bytes);
            return bytes;
        });
    }
}
