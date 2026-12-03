package net.fabricmc.loader.api;

/**
 * Kiln's stand-in for Fabric Loader's {@code SemanticVersion}: a version of numeric parts, a pre-release and a build
 * ({@link kiln.Versions}, D-253). The game's own version is one (26.3), as in Fabric.
 */
public interface SemanticVersion extends Version {
    /** A part that stands for any number: {@code 1.2.x} in a fabric.mod.json requirement. */
    int COMPONENT_WILDCARD = Integer.MIN_VALUE;

    int getVersionComponentCount();

    int getVersionComponent(int pos);

    java.util.Optional<String> getPrereleaseKey();

    java.util.Optional<String> getBuildKey();

    boolean hasWildcard();

    default int compareTo(SemanticVersion other) {
        return kiln.Versions.compare(this, other);
    }

    static SemanticVersion parse(String text) throws VersionParsingException {
        return kiln.Versions.semantic(text, false);
    }
}
