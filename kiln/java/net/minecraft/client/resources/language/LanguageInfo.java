package net.minecraft.client.resources.language;

/** Kiln's stand-in for {@code LanguageInfo}: a language the game has, as its resources' {@code pack.mcmeta} says. */
public record LanguageInfo(String region, String name, boolean bidirectional) {
    /** "Name (Region)", as the game's language list shows it. */
    public net.minecraft.network.chat.Component toComponent() {
        return net.minecraft.network.chat.Component.literal(name + " (" + region + ")");
    }
}
