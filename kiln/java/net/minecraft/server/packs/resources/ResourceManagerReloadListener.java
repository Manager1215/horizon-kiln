package net.minecraft.server.packs.resources;

/**
 * Kiln's stand-in for {@code ResourceManagerReloadListener} (D-343): a reload listener with no preparation, which
 * reloads from the resources after the barrier, as the game's (WorldWeaver's wisp textures).
 */
public interface ResourceManagerReloadListener extends PreparableReloadListener {
    @Override
    default java.util.concurrent.CompletableFuture<Void> reload(PreparableReloadListener.SharedState state,
            java.util.concurrent.Executor prepare, PreparableReloadListener.PreparationBarrier barrier,
            java.util.concurrent.Executor apply) {
        ResourceManager resources = state.resourceManager();
        return barrier.wait(net.minecraft.util.Unit.INSTANCE).thenRunAsync(() -> onResourceManagerReload(resources), apply);
    }

    void onResourceManagerReload(ResourceManager resources);
}
