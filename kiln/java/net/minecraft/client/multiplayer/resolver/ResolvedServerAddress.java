package net.minecraft.client.multiplayer.resolver;

/** Kiln's stand-in for {@code ResolvedServerAddress} (moved out of kiln/java-gen, D-305): a socket address. */
public interface ResolvedServerAddress {
    java.lang.String getHostName();
    java.lang.String getHostIp();
    int getPort();
    java.net.InetSocketAddress asInetSocketAddress();

    static net.minecraft.client.multiplayer.resolver.ResolvedServerAddress from(java.net.InetSocketAddress address) {
        return new ResolvedServerAddress() {
            @Override
            public java.lang.String getHostName() { return address.getAddress().getHostName(); }

            @Override
            public java.lang.String getHostIp() { return address.getAddress().getHostAddress(); }

            @Override
            public int getPort() { return address.getPort(); }

            @Override
            public java.net.InetSocketAddress asInetSocketAddress() { return address; }
        };
    }
}
