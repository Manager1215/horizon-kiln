package net.fabricmc.fabric.api.networking.v1;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;

/**
 * Kiln's stand-in for the Fabric API's {@code FriendlyByteBufs}: buffers a mod writes its payload into, on the heap
 * (Better Combat writes its weapon registry into one at the server's start, D-354).
 */
public class FriendlyByteBufs {
    protected FriendlyByteBufs() {}

    /** An empty buffer nothing is written into. */
    public static FriendlyByteBuf empty() {
        return new FriendlyByteBuf(Unpooled.EMPTY_BUFFER);
    }

    /** A new buffer that grows as it is written. */
    public static FriendlyByteBuf create() {
        return new FriendlyByteBuf(Unpooled.buffer());
    }

    /** A copy of {@code buf}'s readable bytes. */
    public static FriendlyByteBuf copy(ByteBuf buf) {
        return new FriendlyByteBuf(buf.copy());
    }
}
