package net.fabricmc.loader.impl;

/**
 * Kiln's stand-in for Fabric Loader's {@code FabricLoaderImpl}: its {@code INSTANCE} answers as {@code
 * net.fabricmc.loader.api.FabricLoader.getInstance()} does (the game's folders, the mods, the client), for mods that
 * reach the loader's implementation directly (D-313; the generated one gave null folders).
 */
public class FabricLoaderImpl extends net.fabricmc.loader.FabricLoader {
    public static final FabricLoaderImpl INSTANCE = new FabricLoaderImpl();

    protected FabricLoaderImpl() {
        super();
    }

    /** Fabric's start sets which game it runs; Kiln's game is Horizon's, so nothing changes. */
    public void setGameProvider(net.fabricmc.loader.impl.game.GameProvider provider) {}
}
