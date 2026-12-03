package net.minecraft.client.multiplayer.resolver;

/**
 * Kiln's stand-in for {@code ServerAddress} (moved out of kiln/java-gen, D-305): a host and a port, as the server list
 * writes them ({@code host}, {@code host:port}, {@code [v6]:port}). Horizon's server list is Rust; Kiln's run before the
 * game resolves one with the mods' mixins in the resolver (Fast IP Ping, kiln.Gaps).
 */
public class ServerAddress {
    private final java.lang.String host;
    private final int port;

    public ServerAddress(java.lang.String host, int port) {
        this.host = host;
        this.port = port;
    }

    public java.lang.String getHost() { return host; }

    public int getPort() { return port; }

    /** {@code host}, {@code host:port} or {@code [v6]:port}; port 25565 when none; an unreadable one is {@code server:25565}. */
    public static net.minecraft.client.multiplayer.resolver.ServerAddress parseString(java.lang.String text) {
        ServerAddress parsed = kiln$parse(text);
        return parsed != null ? parsed : new ServerAddress("server", 25565);
    }

    public static boolean isValidAddress(java.lang.String text) {
        return kiln$parse(text) != null;
    }

    private static ServerAddress kiln$parse(java.lang.String text) {
        if (text == null) {
            return null;
        }
        java.lang.String s = text.trim();
        java.lang.String host = s;
        int port = 25565;
        if (s.startsWith("[")) {
            int end = s.indexOf(']');
            if (end < 0) {
                return null;
            }
            host = s.substring(1, end);
            java.lang.String rest = s.substring(end + 1);
            if (rest.startsWith(":")) {
                port = kiln$port(rest.substring(1));
            } else if (!rest.isEmpty()) {
                return null;
            }
        } else if (s.indexOf(':') >= 0 && s.indexOf(':') == s.lastIndexOf(':')) {
            int colon = s.indexOf(':');
            host = s.substring(0, colon);
            port = kiln$port(s.substring(colon + 1));
        }
        return host.isEmpty() || port < 0 ? null : new ServerAddress(host, port);
    }

    private static int kiln$port(java.lang.String text) {
        try {
            int port = Integer.parseInt(text);
            return port >= 0 && port <= 65535 ? port : -1;
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    @Override
    public java.lang.String toString() {
        return host.indexOf(':') >= 0 ? "[" + host + "]:" + port : host + ":" + port;
    }

    @Override
    public boolean equals(java.lang.Object other) {
        return other instanceof ServerAddress a && a.port == port && java.util.Objects.equals(a.host, host);
    }

    @Override
    public int hashCode() {
        return java.util.Objects.hash(host, port);
    }

    protected ServerAddress() {
        this("server", 25565);
    }
}
