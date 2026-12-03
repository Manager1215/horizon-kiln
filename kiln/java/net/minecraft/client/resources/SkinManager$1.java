package net.minecraft.client.resources;

/**
 * The game's {@code SkinManager$1}, the anonymous cache loader of its skin cache, by name only. CustomSkinLoader's
 * bootstrap retargets its Mixin config at the classes it patches, this one among them; with no such class Mixin
 * could not resolve the target and threw on every class it loaded afterwards, so another mod's mixins were lost
 * (D-366). Kiln's skins are Horizon's: there is no cache to load, and CustomSkinLoader's patch finds nothing here.
 */
final class SkinManager$1 {
    private SkinManager$1() {}
}
