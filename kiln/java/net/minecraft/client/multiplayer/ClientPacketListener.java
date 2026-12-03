package net.minecraft.client.multiplayer;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Kiln's stand-in for {@code ClientPacketListener}: the connection to the world, for what it knows: the advancements,
 * the players it lists (as the window's player list has them each tick), and the commands a mod sends as the player,
 * which the game sends on (the mods' client commands first, as Fabric's take them).
 */
public class ClientPacketListener extends ClientCommonPacketListenerImpl {
    public ClientPacketListener() {
        this.minecraft = net.minecraft.client.Minecraft.getInstance();
    }

    private final ClientAdvancements advancements = new ClientAdvancements();
    /** The level of this connection, as the game's field (mods' mixins read it): the window's, once it has one. */
    private ClientLevel level;

    public ClientLevel getLevel() {
        return level;
    }

    /** Kiln's own: the level the game set. */
    public void kiln$level(ClientLevel level) {
        this.level = level;
    }
    /** The listed players by UUID, in the game's order; one stays the same object while listed, as in vanilla. */
    private final Map<UUID, PlayerInfo> players = new LinkedHashMap<>();

    /** The registries the game holds, for the codecs that read and write registry entries by name. */
    /** What the client knows of the recipes, as the level's (Just Enough Breeding's plugin asks here, D-171). */
    public net.minecraft.world.item.crafting.RecipeAccess recipes() {
        return ClientLevel.RECIPES;
    }

    public net.minecraft.core.RegistryAccess.Frozen registryAccess() {
        return REGISTRIES;
    }

    /** Kiln's registries (what the mods register and the game's entries Kiln names), as every level's. */
    private static final net.minecraft.core.RegistryAccess.Frozen REGISTRIES = net.minecraft.core.RegistryAccess.KILN;

    public ClientAdvancements getAdvancements() {
        return advancements;
    }

    public Collection<PlayerInfo> getOnlinePlayers() {
        return Collections.unmodifiableCollection(players.values());
    }

    /** The players the list shows: Horizon's list has only those. */
    public Collection<PlayerInfo> getListedOnlinePlayers() {
        return getOnlinePlayers();
    }

    public Collection<UUID> getOnlinePlayerIds() {
        return Collections.unmodifiableSet(players.keySet());
    }

    public PlayerInfo getPlayerInfo(UUID id) {
        return players.get(id);
    }

    public PlayerInfo getPlayerInfo(String name) {
        for (PlayerInfo info : players.values()) {
            if (info.kiln$name().equals(name)) {
                return info;
            }
        }
        return null;
    }

    public PlayerInfo getPlayerInfoIgnoreCase(String name) {
        for (PlayerInfo info : players.values()) {
            if (info.kiln$name().equalsIgnoreCase(name)) {
                return info;
            }
        }
        return null;
    }

    private final net.minecraft.network.Connection connection = new net.minecraft.network.Connection(
            net.minecraft.network.protocol.PacketFlow.CLIENTBOUND);

    /** The link to the server: a single-player world's is in memory. */
    public net.minecraft.network.Connection getConnection() {
        connection.kiln$state(net.minecraft.client.Minecraft.getInstance().hasSingleplayerServer(),
                net.minecraft.client.Minecraft.getInstance().getConnection() == this);
        return connection;
    }

    /** The world's experimental features: Kiln knows of none. */
    public net.minecraft.world.flag.FeatureFlagSet enabledFeatures() {
        return net.minecraft.world.flag.FeatureFlagSet.of();
    }

    /** The server's brand: the game's server is a vanilla one to the mods. */
    public String serverBrand() {
        return "vanilla";
    }

    /**
     * The server's recipes came (vanilla's item sets and stonecutter list): the mods' mixins into it run here. Kiln's
     * client recipes are {@code kiln.ClientRecipes}'s, given with Fabric's recipe sync just before (D-152).
     */
    public void handleUpdateRecipes(net.minecraft.network.protocol.game.ClientboundUpdateRecipesPacket packet) {}

    /** The recipe book's recipes came: the game's, never told Kiln's client (the mods' mixins into it, D-215). */
    public void handleRecipeBookAdd(net.minecraft.network.protocol.game.ClientboundRecipeBookAddPacket packet) {}

    public void handleRecipeBookRemove(net.minecraft.network.protocol.game.ClientboundRecipeBookRemovePacket packet) {}

    /**
     * The player respawned or changed dimension: the game's; Kiln never calls it (the window's player stays one
     * object). As vanilla's, the new player goes into the level (Architectury's mixins hook that call, D-215).
     */
    public void handleRespawn(net.minecraft.network.protocol.game.ClientboundRespawnPacket packet) {
        // The player is the method's first local, as the game's: Puzzles Lib's respawn hook takes it (D-339).
        net.minecraft.client.player.LocalPlayer player = net.minecraft.client.Minecraft.getInstance().player;
        if (level != null && player != null) {
            level.addEntity(player);
        }
    }

    /** The server's tags came: Kiln's tags are the game's data, read where asked (the mods' mixins into it). */
    @Override
    public void handleUpdateTags(net.minecraft.network.protocol.common.ClientboundUpdateTagsPacket packet) {}

    // What the game's connection handles itself, never told Kiln's client.
    @Override
    public void handleKeepAlive(net.minecraft.network.protocol.common.ClientboundKeepAlivePacket packet) {}

    @Override
    public void handlePing(net.minecraft.network.protocol.common.ClientboundPingPacket packet) {}

    @Override
    public void handleCustomPayload(net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket packet) {}

    @Override
    public void handleRequestCookie(net.minecraft.network.protocol.cookie.ClientboundCookieRequestPacket packet) {}

    @Override
    public net.minecraft.network.protocol.PacketFlow flow() {
        return net.minecraft.network.protocol.PacketFlow.CLIENTBOUND;
    }

    @Override
    public net.minecraft.network.ConnectionProtocol protocol() {
        return net.minecraft.network.ConnectionProtocol.PLAY;
    }

    /** A command, without its slash, sent as the player typed it: the game sends it with the next tick. */
    /**
     * The world joined, the level and the player made: Horizon joins; the mods' mixins in this run as the client's
     * level and player come, before Fabric's {@code JOIN} (Kiln's Mixin bridge, D-106). Kiln gives the packet
     * {@link #kiln$loginPacket} makes (D-354).
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public void handleLogin(net.minecraft.network.protocol.game.ClientboundLoginPacket packet) {
        // The game's handler begins with the thread check, where the mods' mixins inject (Xaero's session, D-338).
        net.minecraft.network.protocol.PacketUtils.ensureRunningOnSameThread((net.minecraft.network.protocol.Packet) packet,
                (net.minecraft.network.PacketListener) null, (net.minecraft.network.PacketProcessor) null);
        // As vanilla's: the server's view distance (the window's own, Kiln has no packet), where Architectury's
        // CLIENT_PLAYER_JOIN fires after (D-215).
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
        mc.options.setServerRenderDistance(packet != null ? packet.chunkRadius() : mc.options.renderDistance().get());
        // As vanilla's: the new player's position reset in the level, where Puzzles Lib's player join event fires
        // after (its ClientPlayerNetworkEvents.Join, D-339).
        if (mc.player != null) {
            mc.player.resetPos();
        }
        // As vanilla's: the connection's level is the client's once the login set it.
        kiln$level(mc.level);
        kiln.Bridge.body(null, packet);
    }

    /**
     * Kiln's own: the login packet a server sends, made of what the window's game says (D-354): the player's id,
     * the level joined and its type, the game mode, the view distance; what Horizon keeps to itself takes vanilla's
     * defaults (a single-player world's 8 players, a server's 20). The mods' handlers of {@link #handleLogin} read it
     * (ViaFabricPlus's player list fix reads its maximum of players).
     */
    public static net.minecraft.network.protocol.game.ClientboundLoginPacket kiln$loginPacket() {
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
        ClientLevel level = mc.level;
        int distance = mc.options.renderDistance().get();
        net.minecraft.world.level.GameType mode = mc.gameMode != null ? mc.gameMode.getPlayerMode()
                : net.minecraft.world.level.GameType.SURVIVAL;
        net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> dimension =
                level != null ? level.dimension() : net.minecraft.world.level.Level.OVERWORLD;
        net.minecraft.network.protocol.game.CommonPlayerSpawnInfo spawn =
                new net.minecraft.network.protocol.game.CommonPlayerSpawnInfo(
                        level != null ? level.dimensionTypeRegistration() : null, dimension, 0L, mode,
                        java.util.Optional.empty(), false, false, java.util.Optional.empty(), 0,
                        level != null ? level.getSeaLevel() : 63);
        return new net.minecraft.network.protocol.game.ClientboundLoginPacket(
                mc.player != null ? mc.player.getId() : 0, level != null && level.getLevelData().isHardcore(),
                java.util.Set.of(dimension), mc.hasSingleplayerServer() ? 8 : 20, distance, distance, false, true,
                false, spawn, mc.hasSingleplayerServer(), false);
    }

    // The game's packet handlers the mods' mixins hook (Xaero's Minimap and its library: blocks, chunks, light, the
    // spawn and the world border, D-338). Horizon handles these packets in Rust and Kiln calls none of them: they are
    // here as the mixins' targets, beginning as the game's do (the thread check, their injection point,
    // PacketUtils), so the mixins apply with what else they add (Xaero's session field and interface on the listener).
    @SuppressWarnings({"unchecked", "rawtypes"})
    public void handleBlockUpdate(net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket packet) {
        net.minecraft.network.protocol.PacketUtils.ensureRunningOnSameThread((net.minecraft.network.protocol.Packet) packet,
                (net.minecraft.network.PacketListener) null, (net.minecraft.network.PacketProcessor) null);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public void handleChunkBlocksUpdate(net.minecraft.network.protocol.game.ClientboundSectionBlocksUpdatePacket packet) {
        net.minecraft.network.protocol.PacketUtils.ensureRunningOnSameThread((net.minecraft.network.protocol.Packet) packet,
                (net.minecraft.network.PacketListener) null, (net.minecraft.network.PacketProcessor) null);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public void handleLevelChunkWithLight(net.minecraft.network.protocol.game.ClientboundLevelChunkWithLightPacket packet) {
        net.minecraft.network.protocol.PacketUtils.ensureRunningOnSameThread((net.minecraft.network.protocol.Packet) packet,
                (net.minecraft.network.PacketListener) null, (net.minecraft.network.PacketProcessor) null);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public void handleLightUpdatePacket(net.minecraft.network.protocol.game.ClientboundLightUpdatePacket packet) {
        net.minecraft.network.protocol.PacketUtils.ensureRunningOnSameThread((net.minecraft.network.protocol.Packet) packet,
                (net.minecraft.network.PacketListener) null, (net.minecraft.network.PacketProcessor) null);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public void handleSetSpawn(net.minecraft.network.protocol.game.ClientboundSetDefaultSpawnPositionPacket packet) {
        net.minecraft.network.protocol.PacketUtils.ensureRunningOnSameThread((net.minecraft.network.protocol.Packet) packet,
                (net.minecraft.network.PacketListener) null, (net.minecraft.network.PacketProcessor) null);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public void handleInitializeBorder(net.minecraft.network.protocol.game.ClientboundInitializeBorderPacket packet) {
        net.minecraft.network.protocol.PacketUtils.ensureRunningOnSameThread((net.minecraft.network.protocol.Packet) packet,
                (net.minecraft.network.PacketListener) null, (net.minecraft.network.PacketProcessor) null);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private void queueLightRemoval(net.minecraft.network.protocol.game.ClientboundForgetLevelChunkPacket packet) {
        net.minecraft.network.protocol.PacketUtils.ensureRunningOnSameThread((net.minecraft.network.protocol.Packet) packet,
                (net.minecraft.network.PacketListener) null, (net.minecraft.network.PacketProcessor) null);
    }

    /** The connection closed: Horizon's; here for the mods' mixins (Xaero's session's end, D-338). */
    public void close() {}

    /**
     * The game's: something was taken from the ground, as the server's packet tells the client, in the game's order, on
     * the client's thread. Horizon plays the pickup's sound and flies the taken thing into the taker; Kiln calls this
     * for the mods' mixins (Pick Up Notifier's notice) in two ways. For each of Horizon's pickups the next tick
     * (horizon-gaps {@code pickups}, {@code kiln.Pickups}, D-304), the taken entity in the level for the call, whose
     * stack isn't shrunk: the entity is only the call's. And for a take Kiln's code makes ({@link #kiln$take}), the item
     * the one handed over with the packet; its stack is shrunk as the game's body does, which Iceberg's new-item event
     * hooks (Item Highlighter, D-339). The taker is the window's player when the level has no other by the id.
     */
    public void handleTakeItemEntity(net.minecraft.network.protocol.game.ClientboundTakeItemEntityPacket packet) {
        net.minecraft.network.protocol.PacketUtils.ensureRunningOnSameThread(packet, this,
                this.minecraft.packetProcessor());
        net.minecraft.world.entity.Entity entity = kiln$entity(packet.getItemId());
        net.minecraft.world.entity.LivingEntity living = kiln$living(packet.getPlayerId());
        if (living == null) {
            living = minecraft.player;
        }
        if (entity == null) {
            return;
        }
        if (entity == taking) {
            if (entity instanceof net.minecraft.world.entity.item.ItemEntity item) {
                net.minecraft.world.item.ItemStack stack = item.getItem();
                if (!stack.isEmpty()) {
                    stack.shrink(packet.getAmount());
                }
            }
        } else if (living != null) {
            kiln.Pickups.handled(entity, packet.getAmount());
        }
    }

    /** The item Kiln hands over with a take ({@link #kiln$take}), until its packet is handled. */
    private net.minecraft.world.entity.Entity taking;

    /**
     * Kiln's own: {@code entity} (an item or orb, a copy for the client) taken by the entity of id {@code taker},
     * {@code amount} of it, as the server's packet tells the client: handled on the client's thread.
     */
    public static void kiln$take(net.minecraft.world.entity.Entity entity, int taker, int amount) {
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
        if (mc == null) {
            return;
        }
        mc.execute(() -> {
            ClientPacketListener listener = mc.getConnection();
            if (listener == null) {
                return;
            }
            listener.taking = entity;
            try {
                listener.handleTakeItemEntity(
                        new net.minecraft.network.protocol.game.ClientboundTakeItemEntityPacket(entity.getId(), taker, amount));
            } catch (RuntimeException | LinkageError e) {
                kiln.Mixins.threw(e, "ClientPacketListener.handleTakeItemEntity");
            } finally {
                listener.taking = null;
            }
        });
    }

    private net.minecraft.world.entity.Entity kiln$entity(int id) {
        if (taking != null && taking.getId() == id) {
            return taking;
        }
        return level == null ? null : level.getEntity(id);
    }

    private net.minecraft.world.entity.LivingEntity kiln$living(int id) {
        net.minecraft.world.entity.Entity entity = level == null ? null : level.getEntity(id);
        return entity instanceof net.minecraft.world.entity.LivingEntity living ? living : null;
    }

    public void sendCommand(String command) {
        kiln.Native.send(true, strip(command));
    }

    /**
     * A chat message sent as the player, as typed in the chat: the game sends it signed (a message that starts with a
     * slash is a command) with the next tick.
     */
    public void sendChat(String message) {
        kiln.Native.sendChat(message);
    }

    /** A command, without its slash, sent as code's own (a clicked link's): the game sends it with the next tick. */
    public void sendUnattendedCommand(String command, net.minecraft.client.gui.screens.Screen screen) {
        kiln.Native.send(false, strip(command));
    }

    private static String strip(String command) {
        return command.startsWith("/") ? command.substring(1) : command;
    }

    /**
     * Kiln's own: the players the game lists now, {@code <uuid>:<game mode>:<latency>:<name>} entries joined by
     * {@code ,} ({@link PlayerInfo}). A player still listed keeps their object.
     */
    public void kiln$players(String field) {
        List<PlayerInfo> now = new ArrayList<>();
        for (String entry : field.split(",")) {
            PlayerInfo info = entry.isEmpty() ? null : PlayerInfo.kiln$parse(entry);
            if (info != null) {
                now.add(info);
            }
        }
        Map<UUID, PlayerInfo> kept = new LinkedHashMap<>();
        for (PlayerInfo info : now) {
            PlayerInfo old = players.get(info.kiln$id());
            if (old != null) {
                old.kiln$update(info);
                info = old;
            }
            kept.put(info.kiln$id(), info);
        }
        players.clear();
        players.putAll(kept);
    }
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    private net.minecraft.client.multiplayer.ClientSuggestionProvider suggestionsProvider;
    public net.minecraft.util.RandomSource random;
    private com.mojang.brigadier.CommandDispatcher<net.minecraft.client.multiplayer.ClientSuggestionProvider> commands;
    public net.minecraft.network.chat.LocalChatSession chatSession;
    public net.minecraft.network.chat.SignedMessageChain.Encoder signedMessageEncoder;
    public net.minecraft.client.multiplayer.ClientSuggestionProvider getSuggestionsProvider() { kiln.Missing.called("net.minecraft.client.multiplayer.ClientPacketListener.getSuggestionsProvider"); return null; }
    public void handleSystemChat(net.minecraft.network.protocol.game.ClientboundSystemChatPacket p0) { kiln.Missing.called("net.minecraft.client.multiplayer.ClientPacketListener.handleSystemChat"); }
    public void handleContainerSetSlot(net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket p0) { kiln.Missing.called("net.minecraft.client.multiplayer.ClientPacketListener.handleContainerSetSlot"); }
    public void handleCommands(net.minecraft.network.protocol.game.ClientboundCommandsPacket p0) { kiln.Missing.called("net.minecraft.client.multiplayer.ClientPacketListener.handleCommands"); }
    public boolean onlineMode() { kiln.Missing.called("net.minecraft.client.multiplayer.ClientPacketListener.onlineMode"); return false; }
    public boolean isAcceptingMessages() { kiln.Missing.called("net.minecraft.client.multiplayer.ClientPacketListener.isAcceptingMessages"); return false; }
    public com.mojang.authlib.GameProfile getLocalGameProfile() { kiln.Missing.called("net.minecraft.client.multiplayer.ClientPacketListener.getLocalGameProfile"); return null; }
    public com.mojang.brigadier.CommandDispatcher<net.minecraft.client.multiplayer.ClientSuggestionProvider> getCommands() { kiln.Missing.called("net.minecraft.client.multiplayer.ClientPacketListener.getCommands"); return null; }
    public net.minecraft.client.DebugQueryHandler getDebugQueryHandler() { kiln.Missing.called("net.minecraft.client.multiplayer.ClientPacketListener.getDebugQueryHandler"); return null; }
    public java.util.Set<net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level>> levels() { kiln.Missing.called("net.minecraft.client.multiplayer.ClientPacketListener.levels"); return new java.util.HashSet<>(); }
    public void setKeyPair(net.minecraft.world.entity.player.ProfileKeyPair p0) { kiln.Missing.called("net.minecraft.client.multiplayer.ClientPacketListener.setKeyPair"); }
    public net.minecraft.client.multiplayer.ServerData getServerData() { kiln.Missing.called("net.minecraft.client.multiplayer.ClientPacketListener.getServerData"); return null; }
    public net.minecraft.world.scores.Scoreboard scoreboard() { kiln.Missing.called("net.minecraft.client.multiplayer.ClientPacketListener.scoreboard"); return null; }
    public net.minecraft.client.multiplayer.SessionSearchTrees searchTrees() { kiln.Missing.called("net.minecraft.client.multiplayer.ClientPacketListener.searchTrees"); return null; }
    public void setClientLoaded(boolean p0) { kiln.Missing.called("net.minecraft.client.multiplayer.ClientPacketListener.setClientLoaded"); }
    public static enum CommandCheckResult {
        NO_ISSUES, PARSE_ERRORS, SIGNATURE_REQUIRED, PERMISSIONS_REQUIRED;
    }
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
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    public net.minecraft.network.HashedPatchMap.HashGenerator decoratedHashOpsGenenerator() { kiln.Missing.called("net.minecraft.client.multiplayer.ClientPacketListener.decoratedHashOpsGenenerator"); return null; }
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.

    /**
     * The game's: a player's signed chat message come from the server. Kiln's connection gets none (a player's message
     * comes as the game's text, D-307); here for the mods' mixins on its way (Chat Heads takes the sender here).
     */
    public void handlePlayerChat(net.minecraft.network.protocol.game.ClientboundPlayerChatPacket packet) {
        PlayerInfo info = this.getPlayerInfo(packet.sender());
        if (info == null) {
            return;
        }
        net.minecraft.network.chat.PlayerChatMessage message = null;
        net.minecraft.client.Minecraft.getInstance().gui.chatListener().handlePlayerChatMessage(message,
                info.getProfile(), packet.chatType());
    }

    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
}
