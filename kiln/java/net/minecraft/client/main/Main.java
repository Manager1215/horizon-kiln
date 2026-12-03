package net.minecraft.client.main;

/**
 * Kiln's stand-in for the game client's {@code Main}: the game's start, which reads the launch arguments and makes the
 * client. Horizon starts the game; Kiln calls {@code main} once, after the mods' {@code preLaunch} entrypoints and
 * before it makes the client, so what a mod's mixin puts at its head runs where it does under Fabric (Not Enough
 * Crashes keeps its platform there, D-282). It runs the game's {@code Bootstrap} as the game's does (a mod's mixin at
 * its tail, D-314), and nothing else.
 */
public final class Main {
    private Main() {}

    public static void main(String[] args) {
        net.minecraft.server.Bootstrap.bootStrap();
    }
}
