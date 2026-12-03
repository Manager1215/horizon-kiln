package net.minecraft.server;

import java.io.PrintStream;

/**
 * Kiln's stand-in for {@code Bootstrap}: the game fills its registries here, once, from its {@code Main} before the
 * client is made and the mods' entrypoints run. Horizon has done that work; Kiln's {@code Main} calls
 * {@link #bootStrap()} at the same point, so what a mod's mixin puts at its tail runs where it does under Fabric
 * (Cristel Lib reads its structure configs there, D-314).
 */
public class Bootstrap {
    public static final PrintStream STDOUT = System.out;
    private static volatile boolean isBootstrapped;

    public Bootstrap() {}

    public static void bootStrap() {
        if (isBootstrapped) {
            return;
        }
        isBootstrapped = true;
    }

    public static void validate() {}

    public static void realStdoutPrintln(String message) {
        STDOUT.println(message);
    }
}
