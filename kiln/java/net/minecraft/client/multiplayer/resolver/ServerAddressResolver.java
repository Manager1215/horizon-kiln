package net.minecraft.client.multiplayer.resolver;

/**
 * Kiln's stand-in for {@code ServerAddressResolver} (moved out of kiln/java-gen, D-305): the system's resolver is a
 * lambda, as the game's is ({@code lambda$static$0}, where Fast IP Ping's mixin keeps a literal address's host name and
 * so skips a reverse lookup). Horizon resolves addresses in Rust; Kiln's run before the game resolves one to show the
 * mod's mixin works (kiln.Gaps).
 */
public interface ServerAddressResolver {
    ServerAddressResolver SYSTEM = address -> {
        try {
            java.net.InetAddress resolved = java.net.InetAddress.getByName(address.getHost());
            return java.util.Optional.of(
                    ResolvedServerAddress.from(new java.net.InetSocketAddress(resolved, address.getPort())));
        } catch (java.net.UnknownHostException e) {
            return java.util.Optional.empty();
        }
    };

    java.util.Optional<net.minecraft.client.multiplayer.resolver.ResolvedServerAddress> resolve(net.minecraft.client.multiplayer.resolver.ServerAddress p0);
}
