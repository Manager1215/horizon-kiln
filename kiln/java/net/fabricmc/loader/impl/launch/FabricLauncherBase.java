package net.fabricmc.loader.impl.launch;

/**
 * Kiln's stand-in for Fabric Loader's {@code FabricLauncherBase}: {@link #getLauncher()} is Kiln's own
 * ({@link kiln.Launcher}), which appends a jar a mod adds to the class path and answers the rest as the game runs.
 */
public abstract class FabricLauncherBase implements FabricLauncher {
    protected FabricLauncherBase() {}

    public static FabricLauncher getLauncher() {
        return kiln.Launcher.INSTANCE;
    }
}
