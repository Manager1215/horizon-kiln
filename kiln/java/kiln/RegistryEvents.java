package kiln;

import java.util.Map;
import java.util.WeakHashMap;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.registry.RegistryEntryAddedCallback;
import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;

/**
 * The Fabric API's per-registry events (D-270). {@code RegistryEntryAddedCallback.event(registry)} is made once a
 * registry; a listener hears the entries the registry already has as it registers (as Fabric's does), then each entry
 * {@code MappedRegistry.kiln$add} puts in.
 */
public final class RegistryEvents {
    private static final Map<Registry<?>, Event<?>> ADDED = new WeakHashMap<>();

    private RegistryEvents() {}

    @SuppressWarnings("unchecked")
    public static <T> Event<RegistryEntryAddedCallback<T>> added(Registry<T> registry) {
        synchronized (ADDED) {
            return (Event<RegistryEntryAddedCallback<T>>) ADDED.computeIfAbsent(registry, r -> make(registry));
        }
    }

    private static <T> Event<RegistryEntryAddedCallback<T>> make(Registry<T> registry) {
        Event<RegistryEntryAddedCallback<T>> inner = Event.kiln$of(listeners -> (rawId, id, value) -> {
            for (RegistryEntryAddedCallback<T> l : listeners) {
                l.onEntryAdded(rawId, id, value);
            }
        });
        return new Event<>() {
            {
                this.invoker = inner.invoker();
            }

            @Override
            public void register(RegistryEntryAddedCallback<T> listener) {
                inner.register(listener);
                int rawId = 0;
                for (Identifier id : registry.keySet()) {
                    listener.onEntryAdded(rawId++, id, registry.getValue(id));
                }
            }

            @Override
            public boolean kiln$heard() {
                return inner.kiln$heard();
            }

            @Override
            public int kiln$listeners() {
                return inner.kiln$listeners();
            }
        };
    }

    /** An entry {@code registry} took: told to the registry's listeners. */
    @SuppressWarnings("unchecked")
    public static <T> void fire(Registry<T> registry, int rawId, Identifier id, T value) {
        Event<RegistryEntryAddedCallback<T>> event;
        synchronized (ADDED) {
            event = (Event<RegistryEntryAddedCallback<T>>) ADDED.get(registry);
        }
        if (event != null) {
            event.invoker().onEntryAdded(rawId, id, value);
        }
    }

    private static final Map<Object, Event<?>> RULES = java.util.Collections.synchronizedMap(new java.util.IdentityHashMap<>());

    /** A game rule's change event: made once a rule; Kiln has no server game rules to change it, so it stays quiet. */
    @SuppressWarnings("unchecked")
    public static <T> Event<T> quiet(Object key) {
        return (Event<T>) RULES.computeIfAbsent(key, k -> Event.kiln$of(listeners -> null));
    }
}
