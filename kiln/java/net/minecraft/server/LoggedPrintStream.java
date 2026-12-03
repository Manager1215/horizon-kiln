package net.minecraft.server;

/**
 * Kiln's stand-in for {@code LoggedPrintStream} (D-349): the print stream the game puts over {@code System.out} and
 * {@code System.err}, so a mod's prints reach the log. A {@link java.io.PrintStream} as the game's is: Yumi MC Core
 * (LambDynamicLights) makes its own and hands it to {@code System.setOut}. Kiln's prints what it is given as it is.
 */
public class LoggedPrintStream extends java.io.PrintStream {
    protected final String name;

    public LoggedPrintStream(String name, java.io.OutputStream out) {
        super(out == null ? java.io.OutputStream.nullOutputStream() : out, true);
        this.name = name;
    }

    protected LoggedPrintStream() {
        this("STDOUT", System.out);
    }
}
