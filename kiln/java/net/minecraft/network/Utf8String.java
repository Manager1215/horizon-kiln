package net.minecraft.network;

/**
 * Kiln's stand-in for {@code Utf8String} (moved out of kiln/java-gen, D-305): the protocol's string, its UTF-8 bytes'
 * count as a {@link VarInt} and then the bytes, at most {@code maxLength} chars. Horizon's network is Rust; Kiln's run
 * before the game calls these with the mods' mixins in them (Krypton replaces {@code write}) to check them (kiln.Gaps).
 */
public class Utf8String {
    public Utf8String() {  }

    public static java.lang.String read(io.netty.buffer.ByteBuf buf, int maxLength) {
        int bytes = VarInt.read(buf);
        int most = io.netty.buffer.ByteBufUtil.utf8MaxBytes(maxLength);
        if (bytes > most) {
            throw new io.netty.handler.codec.DecoderException(
                    "The received encoded string buffer length is longer than maximum allowed (" + bytes + " > " + most + ")");
        }
        if (bytes < 0) {
            throw new io.netty.handler.codec.DecoderException(
                    "The received encoded string buffer length is less than zero! Weird string!");
        }
        if (bytes > buf.readableBytes()) {
            throw new io.netty.handler.codec.DecoderException("Not enough bytes in buffer, expected " + bytes);
        }
        java.lang.String text = buf.toString(buf.readerIndex(), bytes, java.nio.charset.StandardCharsets.UTF_8);
        buf.readerIndex(buf.readerIndex() + bytes);
        if (text.length() > maxLength) {
            throw new io.netty.handler.codec.DecoderException(
                    "The received string length is longer than maximum allowed (" + text.length() + " > " + maxLength + ")");
        }
        return text;
    }

    public static void write(io.netty.buffer.ByteBuf buf, java.lang.CharSequence text, int maxLength) {
        if (text.length() > maxLength) {
            throw new io.netty.handler.codec.EncoderException(
                    "String too big (was " + text.length() + " characters, max " + maxLength + ")");
        }
        byte[] bytes = text.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8);
        int most = io.netty.buffer.ByteBufUtil.utf8MaxBytes(maxLength);
        if (bytes.length > most) {
            throw new io.netty.handler.codec.EncoderException(
                    "String too big (was " + bytes.length + " bytes encoded, max " + most + ")");
        }
        VarInt.write(buf, bytes.length);
        buf.writeBytes(bytes);
    }
}
