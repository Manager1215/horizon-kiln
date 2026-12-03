package net.minecraft.server.network;

import net.minecraft.server.level.ServerPlayer;

/**
 * Kiln's stand-in for {@code ServerConfigurationPacketListenerImpl}: a joining player's configuration connection, as
 * Fabric's {@code ServerConfigurationConnectionEvents} hand it over (D-199). Kiln runs the configuration where the
 * player's play connection starts, so the player is already the one the server's call describes. A packet a mod makes
 * with {@code ServerConfigurationNetworking.createClientboundPacket} goes to the player's window; the game's own
 * configuration is Horizon's.
 */
public class ServerConfigurationPacketListenerImpl extends ServerCommonPacketListenerImpl
        implements net.minecraft.network.protocol.configuration.ServerConfigurationPacketListener,
        net.minecraft.network.TickablePacketListener,
        // Fabric's injected interface, as on the game's (Emotecraft's configuration task casts to it, D-366).
        net.fabricmc.fabric.api.networking.v1.FabricServerConfigurationPacketListenerImpl {
    private final ServerPlayer player;

    /** Kiln's own: the configuration of {@code player}. */
    public ServerConfigurationPacketListenerImpl(ServerPlayer player) {
        // Its link, in memory as the game's own world is (Forge Config API Port's sync asks), set by the superclass's
        // constructor as in the game, so a mixin's field initializer that reads it finds it (D-366).
        super(null, ServerGamePacketListenerImpl.kiln$link(), null);
        this.player = player;
    }

    public ServerConfigurationPacketListenerImpl(net.minecraft.server.MinecraftServer p0, net.minecraft.network.Connection p1,
            CommonListenerCookie p2) {
        super(p0, p1, p2);
        this.player = null;
    }

    protected ServerConfigurationPacketListenerImpl() {
        this.player = null;
    }

    /** Kiln's own: the player configured. */
    public ServerPlayer kiln$player() {
        return player;
    }

    public void send(net.minecraft.network.protocol.Packet<?> packet) {
        if (packet instanceof kiln.Net.ConfigurationPacket payload && player != null) {
            kiln.Net.sendConfigurationToPlayer(player, payload.payload());
            return;
        }
        kiln.Missing.called("net.minecraft.server.network.ServerConfigurationPacketListenerImpl.send("
                + (packet == null ? "null" : packet.getClass().getSimpleName()) + ")");
    }

    /** The game's own signature, as mods call it (Tech Reborn's ore depths, with a null listener). */
    public void send(net.minecraft.network.protocol.Packet<?> packet, io.netty.channel.ChannelFutureListener listener) {
        send(packet);
    }

    public void send(net.minecraft.network.protocol.Packet<?> packet, java.lang.Object listener) {
        send(packet);
    }

    /** A mod refusing the player (its mod missing on their side): Kiln's sides load the same mods, so it is logged. */
    @Override
    public void disconnect(net.minecraft.network.chat.Component reason) {
        kiln.Native.log("a mod's configuration would disconnect " + (player == null ? "a player"
                : player.getName().getString()) + ": " + (reason == null ? "" : reason.getString()));
    }

    public void onDisconnect(net.minecraft.network.DisconnectionDetails p0) { kiln.Missing.called("net.minecraft.server.network.ServerConfigurationPacketListenerImpl.onDisconnect"); }
    public boolean isAcceptingMessages() { return true; }
    public void handleClientInformation(net.minecraft.network.protocol.common.ServerboundClientInformationPacket p0) { kiln.Missing.called("net.minecraft.server.network.ServerConfigurationPacketListenerImpl.handleClientInformation"); }
    public void handleResourcePackResponse(net.minecraft.network.protocol.common.ServerboundResourcePackPacket p0) { kiln.Missing.called("net.minecraft.server.network.ServerConfigurationPacketListenerImpl.handleResourcePackResponse"); }
    public void handleSelectKnownPacks(net.minecraft.network.protocol.configuration.ServerboundSelectKnownPacks p0) { kiln.Missing.called("net.minecraft.server.network.ServerConfigurationPacketListenerImpl.handleSelectKnownPacks"); }
    public void handleAcceptCodeOfConduct(net.minecraft.network.protocol.configuration.ServerboundAcceptCodeOfConductPacket p0) { kiln.Missing.called("net.minecraft.server.network.ServerConfigurationPacketListenerImpl.handleAcceptCodeOfConduct"); }
    public void handleConfigurationFinished(net.minecraft.network.protocol.configuration.ServerboundFinishConfigurationPacket p0) { kiln.Missing.called("net.minecraft.server.network.ServerConfigurationPacketListenerImpl.handleConfigurationFinished"); }
    public void tick() {}

    /**
     * A mod's configuration task (Fabric's {@code CONFIGURE} listeners add them: Forge Config API Port's config sync,
     * D-235): Kiln has no configuration phase of its own to queue it in, so it starts at once, its packets going where
     * {@link #send} sends them; the client's answer that would finish it is the window's.
     */
    public void addTask(ConfigurationTask task) {
        if (task != null) {
            task.start(this::send);
        }
    }

    /** The task of {@code type} done: nothing waits on it here (each started when added). */
    public void finishCurrentTask(ConfigurationTask.Type type) {}

    /** The game's name for the same (Better Combat's config sync): nothing waits on it here. */
    public void completeTask(ConfigurationTask.Type type) {
        finishCurrentTask(type);
    }
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    public void startConfiguration() { kiln.Missing.called("net.minecraft.server.network.ServerConfigurationPacketListenerImpl.startConfiguration"); }
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    public net.minecraft.server.network.ConfigurationTask currentTask;
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
}
