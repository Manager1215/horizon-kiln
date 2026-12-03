package net.minecraft.network.protocol.game;

/**
 * Kiln's stand-in for {@code ClientboundTakeItemEntityPacket}: an item or orb on the ground taken by an entity, as the
 * server tells the client (the pickup's animation): the taken entity, its taker and how many of it were taken. Horizon
 * sends the game's own; Kiln makes one for each of Horizon's pickups (horizon-gaps {@code pickups}, D-304) and hands
 * one to its client's listener as a player picks an item up ({@code LivingEntity.take}, D-339), for the mods' mixins
 * into {@code ClientPacketListener.handleTakeItemEntity}.
 */
public class ClientboundTakeItemEntityPacket implements net.minecraft.network.protocol.Packet<ClientGamePacketListener> {
    private int itemId;
    private int playerId;
    private int amount;

    public ClientboundTakeItemEntityPacket(int itemId, int playerId, int amount) {
        this.itemId = itemId;
        this.playerId = playerId;
        this.amount = amount;
    }

    protected ClientboundTakeItemEntityPacket() {
    }

    public net.minecraft.network.protocol.PacketType<ClientboundTakeItemEntityPacket> type() {
        return new net.minecraft.network.protocol.PacketType<>(net.minecraft.network.protocol.PacketFlow.CLIENTBOUND,
                net.minecraft.resources.Identifier.withDefaultNamespace("take_item_entity"));
    }

    public void handle(ClientGamePacketListener listener) {
        listener.handleTakeItemEntity(this);
    }

    /** The taken item's or orb's entity id. */
    public int getItemId() {
        return itemId;
    }

    /** The id of the entity that took it. */
    public int getPlayerId() {
        return playerId;
    }

    /** How many of the item were taken. */
    public int getAmount() {
        return amount;
    }
}
