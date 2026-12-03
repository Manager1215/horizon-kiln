package net.fabricmc.loader;

import java.nio.file.Path;

/**
 * Kiln's stand-in for Fabric Loader's old {@code net.fabricmc.loader.FabricLoader}, which the loader still has for
 * mods made before its {@code api} package: its {@code INSTANCE} answers as {@code
 * net.fabricmc.loader.api.FabricLoader.getInstance()} does. SuperMartijn642's Core Lib's mixin plugin reads it as it
 * starts (D-263).
 */
@Deprecated
public abstract class FabricLoader implements net.fabricmc.loader.api.FabricLoader {
    @Deprecated
    public static final FabricLoader INSTANCE = new FabricLoader() {};

    public FabricLoader() {}

    @Override
    public Path getGameDir() {
        return net.fabricmc.loader.api.FabricLoader.getInstance().getGameDir();
    }

    @Override
    public Path getConfigDir() {
        return net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir();
    }
}
