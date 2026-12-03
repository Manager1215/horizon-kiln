package net.minecraft.server.players;

import com.google.gson.JsonObject;
import java.util.Date;
import java.util.UUID;
import net.minecraft.network.chat.Component;

/** Kiln's stand-in for {@code UserBanListEntry}: a banned player, their {@code uuid} and {@code name} in the file (D-328). */
public class UserBanListEntry extends BanListEntry<NameAndId> {
    public UserBanListEntry(NameAndId player) {
        this(player, null, null, null, null);
    }

    public UserBanListEntry(NameAndId player, Date created, String source, Date expires, String reason) {
        super(player, created, source, expires, reason);
    }

    public UserBanListEntry(JsonObject json) {
        super(player(json), json);
    }

    protected UserBanListEntry() {
        this((NameAndId) null);
    }

    /** The player the file names; none without a UUID it can read. */
    private static NameAndId player(JsonObject json) {
        if (!json.has("uuid") || !json.has("name")) {
            return null;
        }
        try {
            return new NameAndId(UUID.fromString(json.get("uuid").getAsString()), json.get("name").getAsString());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    @Override
    public Component getDisplayName() {
        NameAndId player = getUser();
        return player != null ? Component.literal(player.name()) : Component.literal("(Unknown)");
    }

    @Override
    protected void serialize(JsonObject json) {
        NameAndId player = getUser();
        if (player != null) {
            json.addProperty("uuid", player.id().toString());
            json.addProperty("name", player.name());
            super.serialize(json);
        }
    }
}
