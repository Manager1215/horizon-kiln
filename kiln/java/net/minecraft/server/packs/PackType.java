package net.minecraft.server.packs;

/** Kiln's stand-in for {@code PackType}: a pack's client resources or server data, and the folder each is in. */
public enum PackType {
    CLIENT_RESOURCES("assets"),
    SERVER_DATA("data");

    private final String directory;

    PackType(String directory) {
        this.directory = directory;
    }

    public String getDirectory() {
        return directory;
    }
}
