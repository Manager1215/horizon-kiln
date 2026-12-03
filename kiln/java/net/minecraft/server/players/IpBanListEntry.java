package net.minecraft.server.players;

import com.google.gson.JsonObject;
import java.util.Date;
import net.minecraft.network.chat.Component;

/** Kiln's stand-in for {@code IpBanListEntry}: a banned address, its {@code ip} in the file (D-328). */
public class IpBanListEntry extends BanListEntry<String> {
    public IpBanListEntry(String ip) {
        this(ip, null, null, null, null);
    }

    public IpBanListEntry(String ip, Date created, String source, Date expires, String reason) {
        super(ip, created, source, expires, reason);
    }

    public IpBanListEntry(JsonObject json) {
        super(json.has("ip") ? json.get("ip").getAsString() : null, json);
    }

    protected IpBanListEntry() {
        this((String) null);
    }

    @Override
    public Component getDisplayName() {
        return Component.literal(String.valueOf(getUser()));
    }

    @Override
    protected void serialize(JsonObject json) {
        if (getUser() != null) {
            json.addProperty("ip", getUser());
            super.serialize(json);
        }
    }
}
