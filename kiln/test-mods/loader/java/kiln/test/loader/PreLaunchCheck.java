package kiln.test.loader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;
import net.fabricmc.loader.api.entrypoint.PreLaunchEntrypoint;
import net.fabricmc.loader.impl.launch.FabricLauncherBase;

/**
 * The test mod's preLaunch entrypoint (D-270), as MichiJP's MultiLoaderAPI mods use one: it makes a jar and adds it to
 * the class path with {@code FabricLauncherBase.getLauncher().addToClassPath}; {@link Checks} finds the jar's resource
 * through its own class loader.
 */
public final class PreLaunchCheck implements PreLaunchEntrypoint {
    @Override
    public void onPreLaunch() {
        try {
            Path jar = Files.createTempFile("kiln-prelaunch", ".jar");
            jar.toFile().deleteOnExit();
            try (JarOutputStream out = new JarOutputStream(Files.newOutputStream(jar))) {
                out.putNextEntry(new JarEntry("kiln-prelaunch.txt"));
                out.write("added".getBytes(java.nio.charset.StandardCharsets.UTF_8));
                out.closeEntry();
            }
            FabricLauncherBase.getLauncher().addToClassPath(jar);
            System.setProperty("kiln.test.preLaunch", "ran");
        } catch (IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
    }
}
