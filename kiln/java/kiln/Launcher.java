package kiln;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collection;
import java.util.List;
import java.util.jar.JarFile;
import java.util.jar.Manifest;
import net.fabricmc.api.EnvType;
import net.fabricmc.loader.impl.launch.FabricLauncher;
import net.fabricmc.loader.impl.launch.MappingConfiguration;

/**
 * Kiln's {@code FabricLauncher} (D-270), what {@code FabricLauncherBase.getLauncher()} gives. The mods run on the JVM's
 * own class loader, so a jar a mod adds at its {@code preLaunch} (MichiJP's MultiLoaderAPI mods extract the runtime jar
 * for the game version and add it) is appended to that loader's search path through the agent's Instrumentation: its
 * classes load as the mod's own, and Mixin finds their mixins.
 */
public final class Launcher implements FabricLauncher {
    public static final Launcher INSTANCE = new Launcher();
    private final MappingConfiguration mappings = new MappingConfiguration();

    private Launcher() {}

    @Override
    public MappingConfiguration getMappingConfiguration() {
        return mappings;
    }

    @Override
    public void addToClassPath(Path path, String... allowedPrefixes) {
        Mixins.appendToClassPath(path);
    }

    @Override
    public void setAllowedPrefixes(Path path, String... prefixes) {}

    @Override
    public void setValidParentClassPath(Collection<Path> paths) {}

    @Override
    public EnvType getEnvironmentType() {
        return EnvType.CLIENT;
    }

    @Override
    public boolean isClassLoaded(String name) {
        return MixinService.LOADED.contains(name.replace('.', '/'));
    }

    @Override
    public Class<?> loadIntoTarget(String name) {
        try {
            return Class.forName(name, true, getTargetClassLoader());
        } catch (ClassNotFoundException e) {
            throw new IllegalStateException(e);
        }
    }

    @Override
    public InputStream getResourceAsStream(String name) {
        return getTargetClassLoader().getResourceAsStream(name);
    }

    @Override
    public ClassLoader getTargetClassLoader() {
        return ClassLoader.getSystemClassLoader();
    }

    @Override
    public byte[] getClassByteArray(String name, boolean runTransformers) {
        try {
            return MixinService.bytes(name);
        } catch (ClassNotFoundException e) {
            return null;
        } catch (IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
    }

    @Override
    public Manifest getManifest(Path origin) {
        if (!Files.isRegularFile(origin)) {
            return null;
        }
        try (JarFile jar = new JarFile(origin.toFile())) {
            return jar.getManifest();
        } catch (IOException e) {
            return null;
        }
    }

    @Override
    public boolean isDevelopment() {
        return false;
    }

    @Override
    public String getEntrypoint() {
        return "net.minecraft.client.main.Main";
    }

    @Override
    public List<Path> getClassPath() {
        return java.util.Arrays.stream(System.getProperty("java.class.path", "").split(java.io.File.pathSeparator))
                .filter(s -> !s.isEmpty()).map(Path::of).toList();
    }
}
