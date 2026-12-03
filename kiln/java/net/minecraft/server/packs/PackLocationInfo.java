package net.minecraft.server.packs;

/**
 * Kiln's stand-in for {@code PackLocationInfo}: a pack's id, title, source and known-pack name. Written by hand
 * (D-328): the generated one's {@code equals} said false to every pack, itself too.
 */
public record PackLocationInfo(String id, net.minecraft.network.chat.Component title,
        net.minecraft.server.packs.repository.PackSource source,
        java.util.Optional<net.minecraft.server.packs.repository.KnownPack> knownPackInfo) {}
