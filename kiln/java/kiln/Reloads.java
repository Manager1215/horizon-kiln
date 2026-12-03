package kiln;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraft.server.packs.resources.ReloadableResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;

/**
 * The client's resource reload, for the listeners that load data (D-324): the game loads its own resources, so the
 * mods' listeners that read files (Jade's themes: a {@code SimpleJsonResourceReloadListener}) are run once over Kiln's
 * resources, the mods' assets on top of the game's, when the client starts. A mod's own kind of listener registered
 * through Fabric's {@code ResourceLoader} is run too (Presence Footsteps' acoustics, D-327), each on a thread of its
 * own for at most {@link #WAIT_SECONDS}, except the recipe viewers' (JEI's restart: they start from the world's
 * recipes, D-152). One that throws or doesn't finish is said in Kiln's log and skipped.
 */
public final class Reloads {
    private Reloads() {}

    /** How long a mod's own kind of listener may take. */
    static final int WAIT_SECONDS = 10;

    /** The recipe viewers', which restart from the world's recipes, not from the client's start (D-152). */
    private static final List<String> NOT_AT_START = List.of("mezz.jei.", "me.shedaniel.rei.", "dev.emi.");

    /** A line for Kiln's log. */
    public static void say(String line) {
        Mixins.say(line);
    }

    /** Runs the data-loading listeners the mods registered for the client's resources, in the order they came. */
    static void runClient(Minecraft mc) {
        List<PreparableReloadListener> listeners = new ArrayList<>(ResourceLoader.get(PackType.CLIENT_RESOURCES).kiln$listeners());
        if (mc.getResourceManager() instanceof ReloadableResourceManager manager) {
            listeners.addAll(manager.kiln$listeners());
        }
        PreparableReloadListener.SharedState state = new PreparableReloadListener.SharedState(Resources.INSTANCE);
        PreparableReloadListener.PreparationBarrier barrier = new PreparableReloadListener.PreparationBarrier() {
            @Override
            public <T> CompletableFuture<T> wait(T value) {
                return CompletableFuture.completedFuture(value);
            }
        };
        List<PreparableReloadListener> registered = ResourceLoader.get(PackType.CLIENT_RESOURCES).kiln$listeners();
        int ran = 0;
        for (PreparableReloadListener listener : listeners) {
            boolean own = !(listener instanceof SimplePreparableReloadListener<?>);
            if (own && (!registered.contains(listener)
                    || NOT_AT_START.stream().anyMatch(listener.getClass().getName()::startsWith))) {
                continue;
            }
            try {
                if (own) {
                    CompletableFuture<Void> done = new CompletableFuture<>();
                    Thread thread = new Thread(() -> {
                        try {
                            listener.prepareSharedState(state);
                            listener.reload(state, Runnable::run, barrier, Runnable::run).join();
                            done.complete(null);
                        } catch (Throwable t) {
                            done.completeExceptionally(t);
                        }
                    }, "Kiln reload " + listener.getClass().getSimpleName());
                    thread.setDaemon(true);
                    thread.start();
                    done.get(WAIT_SECONDS, java.util.concurrent.TimeUnit.SECONDS);
                } else {
                    listener.prepareSharedState(state);
                    listener.reload(state, Runnable::run, barrier, Runnable::run).join();
                }
                ran++;
            } catch (java.util.concurrent.TimeoutException t) {
                Mixins.say("The reload listener " + listener.getClass().getName() + " took over " + WAIT_SECONDS
                        + " s: left running (D-327)");
            } catch (Throwable t) {
                Throwable cause = t.getCause() != null ? t.getCause() : t;
                Mixins.say("The reload listener " + listener.getClass().getName() + " threw (D-324): " + cause);
            }
        }
        if (ran > 0) {
            Mixins.say("Kiln ran " + ran + " reload listeners of the mods over their assets (D-324, D-327)");
        }
    }
}
