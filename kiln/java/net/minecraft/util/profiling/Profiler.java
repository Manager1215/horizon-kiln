package net.minecraft.util.profiling;

/** Kiln's stand-in for {@code Profiler}: the thread's profiler, always the inactive one (Kiln profiles nothing, D-321). */
public class Profiler {
    public static ProfilerFiller get() {
        return InactiveProfiler.INSTANCE;
    }

    protected Profiler() {
    }
}
