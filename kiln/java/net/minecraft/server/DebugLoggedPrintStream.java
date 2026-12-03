package net.minecraft.server;

/** Kiln's stand-in for {@code DebugLoggedPrintStream} (D-349): the game's print stream that names the caller. */
public class DebugLoggedPrintStream extends LoggedPrintStream {
    public DebugLoggedPrintStream(String name, java.io.OutputStream out) {
        super(name, out);
    }

    protected DebugLoggedPrintStream() {
        super();
    }
}
