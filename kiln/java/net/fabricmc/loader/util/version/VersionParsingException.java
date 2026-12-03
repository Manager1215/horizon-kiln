package net.fabricmc.loader.util.version;

/** Kiln's stand-in for Fabric Loader's old {@code VersionParsingException}: a version text that isn't one. */
public class VersionParsingException extends Exception {
    public VersionParsingException() {
        super();
    }

    public VersionParsingException(Throwable cause) {
        super(cause);
    }

    public VersionParsingException(String message) {
        super(message);
    }

    public VersionParsingException(String message, Throwable cause) {
        super(message, cause);
    }
}
