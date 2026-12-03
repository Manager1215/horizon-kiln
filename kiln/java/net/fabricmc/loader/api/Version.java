package net.fabricmc.loader.api;

/**
 * Kiln's stand-in for Fabric Loader's {@code Version}: a mod's version, as its fabric.mod.json writes it; a
 * {@link SemanticVersion} where the text is one, compared as Fabric compares them ({@link kiln.Versions}, D-253).
 */
public interface Version extends Comparable<Version> {
    String getFriendlyString();

    @Override
    default int compareTo(Version other) {
        return kiln.Versions.compare(this, other);
    }

    static Version parse(String text) throws VersionParsingException {
        return kiln.Versions.parse(text);
    }
}
