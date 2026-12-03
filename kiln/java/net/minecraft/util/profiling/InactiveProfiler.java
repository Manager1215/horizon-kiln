package net.minecraft.util.profiling;

/** Kiln's stand-in for {@code InactiveProfiler}: the profiler that records nothing, as the game's when profiling is off. */
public class InactiveProfiler implements ProfileCollector {
    public static final InactiveProfiler INSTANCE = new InactiveProfiler();

    public void startTick() {
    }

    public void endTick() {
    }

    public void push(String name) {
    }

    public void push(java.util.function.Supplier<String> name) {
    }

    public void markForCharting(net.minecraft.util.profiling.metrics.MetricCategory category) {
    }

    public void pop() {
    }

    public void popPush(String name) {
    }

    public void popPush(java.util.function.Supplier<String> name) {
    }

    public void incrementCounter(String name) {
    }

    public void incrementCounter(String name, int amount) {
    }

    public void incrementCounter(java.util.function.Supplier<String> name, int amount) {
    }

    public ProfileResults getResults() {
        return null;
    }

    public ActiveProfiler.PathEntry getEntry(String path) {
        return null;
    }

    public java.util.Set<com.mojang.datafixers.util.Pair<String, net.minecraft.util.profiling.metrics.MetricCategory>> getChartedPaths() {
        return java.util.Set.of();
    }

    protected InactiveProfiler() {
    }
}
