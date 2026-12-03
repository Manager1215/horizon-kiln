package net.minecraft.network;

/**
 * Kiln's stand-in for {@code VarInt} (moved out of kiln/java-gen, D-305): the protocol's variable-length int, seven bits
 * a byte, low bits first, the high bit set on every byte but the last. Horizon's network is Rust; Kiln's run before the
 * game calls these with the mods' mixins in them (Krypton replaces them) and checks the answers against its own
 * count (kiln.Gaps).
 */
public class VarInt {
    public VarInt() {  }

    /** How many bytes {@code value} takes: 1 to 5. */
    public static int getByteSize(int value) {
        int bytes = 1;
        while ((value >>>= 7) != 0) {
            bytes++;
        }
        return bytes;
    }

    public static int read(io.netty.buffer.ByteBuf buf) {
        int value = 0;
        for (int i = 0; i < 5; i++) {
            byte b = buf.readByte();
            value |= (b & 0x7f) << (7 * i);
            if ((b & 0x80) == 0) {
                return value;
            }
        }
        throw new RuntimeException("VarInt too big");
    }

    public static io.netty.buffer.ByteBuf write(io.netty.buffer.ByteBuf buf, int value) {
        while ((value & ~0x7f) != 0) {
            buf.writeByte((value & 0x7f) | 0x80);
            value >>>= 7;
        }
        buf.writeByte(value);
        return buf;
    }
}
