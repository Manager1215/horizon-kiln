package net.minecraft.network.protocol;

/**
 * Kiln's stand-in for the game's {@code PacketUtils}: the check a packet handler begins with, that it runs on the
 * thread of the game's loop (vanilla hands the packet to that thread and stops otherwise). Horizon receives the packets
 * in Rust and Kiln runs what Java does of them on the game's own thread, so the check passes, the handler goes on and
 * nothing is put off. The mods' mixins look for these calls in the packet handlers and inject after them (Xaero's
 * Minimap's session at {@code handleLogin}, D-338; Pick Up Notifier's in {@code handleTakeItemEntity}).
 */
public class PacketUtils {
    public PacketUtils() {}

    // Not generic as the game's: the same erased methods, and Kiln's listeners aren't all of their packets' kind.
    /** On the server's thread already: nothing to hand over. */
    public static void ensureRunningOnSameThread(Packet<?> packet, net.minecraft.network.PacketListener listener,
            net.minecraft.server.level.ServerLevel level) {}

    /** On the client's thread already: nothing to hand over. */
    public static void ensureRunningOnSameThread(Packet<?> packet, net.minecraft.network.PacketListener listener,
            net.minecraft.network.PacketProcessor processor) {}
}
