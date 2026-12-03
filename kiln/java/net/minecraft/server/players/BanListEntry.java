package net.minecraft.server.players;

import com.google.gson.JsonObject;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import net.minecraft.network.chat.Component;

/**
 * Kiln's stand-in for {@code BanListEntry}: a ban, when it was made, by whom, until when ({@code forever} in the file)
 * and why, as the ban lists' files write it (D-328: LAN World Plug-n-Play reads them).
 */
public abstract class BanListEntry<T> extends StoredUserEntry<T> {
    public static final SimpleDateFormat DATE_FORMAT = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss Z", java.util.Locale.ROOT);
    public static final String EXPIRES_NEVER = "forever";
    protected final Date created;
    protected final String source;
    protected final Date expires;
    protected final String reason;

    public BanListEntry(T user, Date created, String source, Date expires, String reason) {
        super(user);
        this.created = created == null ? new Date() : created;
        this.source = source == null ? "(Unknown)" : source;
        this.expires = expires;
        this.reason = reason == null ? "Banned by an operator." : reason;
    }

    protected BanListEntry(T user, JsonObject json) {
        this(user, date(json, "created"), text(json, "source"), date(json, "expires"), text(json, "reason"));
    }

    protected BanListEntry() {
        this(null, null, null, null, null);
    }

    private static String text(JsonObject json, String key) {
        return json != null && json.has(key) ? json.get(key).getAsString() : null;
    }

    /** A date as the file writes it; none for {@code forever}, a missing one or one it can't read. */
    private static Date date(JsonObject json, String key) {
        String value = text(json, key);
        if (value == null || value.equals(EXPIRES_NEVER)) {
            return null;
        }
        synchronized (DATE_FORMAT) {
            try {
                return DATE_FORMAT.parse(value);
            } catch (ParseException e) {
                return null;
            }
        }
    }

    public Date getCreated() {
        return created;
    }

    public String getSource() {
        return source;
    }

    public Date getExpires() {
        return expires;
    }

    public String getReason() {
        return reason;
    }

    public Component getReasonMessage() {
        return Component.literal(reason);
    }

    public abstract Component getDisplayName();

    @Override
    public boolean hasExpired() {
        return expires != null && expires.before(new Date());
    }

    @Override
    protected void serialize(JsonObject json) {
        synchronized (DATE_FORMAT) {
            json.addProperty("created", DATE_FORMAT.format(created));
            json.addProperty("source", source);
            json.addProperty("expires", expires == null ? EXPIRES_NEVER : DATE_FORMAT.format(expires));
        }
        json.addProperty("reason", reason);
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof BanListEntry<?> entry && java.util.Objects.equals(getUser(), entry.getUser())
                && java.util.Objects.equals(expires, entry.expires) && reason.equals(entry.reason);
    }

    @Override
    public int hashCode() {
        return java.util.Objects.hash(getUser(), expires, reason);
    }
}
