package net.minecraft.server.packs.resources;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import net.minecraft.util.profiling.ProfilerFiller;

/** Kiln's stand-in for {@code SimplePreparableReloadListener} (D-324): prepare, wait for the others, apply. */
public abstract class SimplePreparableReloadListener<T> implements PreparableReloadListener {
    public SimplePreparableReloadListener() {}

    @Override
    public CompletableFuture<Void> reload(SharedState state, Executor prepare, PreparationBarrier barrier,
            Executor apply) {
        ResourceManager resources = state.resourceManager();
        return CompletableFuture.supplyAsync(() -> prepare(resources, net.minecraft.util.profiling.InactiveProfiler.INSTANCE), prepare).thenCompose(barrier::wait)
                .thenAcceptAsync(prepared -> apply(prepared, resources, net.minecraft.util.profiling.InactiveProfiler.INSTANCE), apply);
    }

    protected T prepare(ResourceManager resources, ProfilerFiller profiler) {
        return null;
    }

    protected void apply(T prepared, ResourceManager resources, ProfilerFiller profiler) {}
}
