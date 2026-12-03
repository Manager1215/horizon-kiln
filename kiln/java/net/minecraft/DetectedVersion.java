package net.minecraft;

/**
 * Kiln's stand-in for {@code DetectedVersion}: the game's version as read from its version file, the one
 * {@link SharedConstants} states (D-253). XaeroPlus reads {@code BUILT_IN} and Veinminer {@code tryDetectVersion()} as
 * they start.
 */
public class DetectedVersion {
    public static final WorldVersion BUILT_IN = SharedConstants.getCurrentVersion();

    public DetectedVersion() {}

    public static WorldVersion tryDetectVersion() {
        return BUILT_IN;
    }
}
