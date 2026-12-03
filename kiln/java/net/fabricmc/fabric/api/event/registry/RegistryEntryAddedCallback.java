package net.fabricmc.fabric.api.event.registry;

import net.fabricmc.fabric.api.event.Event;
import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;

/** Kiln's stand-in for the Fabric API's {@code RegistryEntryAddedCallback} (D-270, kiln.RegistryEvents). */
public interface RegistryEntryAddedCallback<T> {
    void onEntryAdded(int rawId, Identifier id, T object);

    static <T> Event<RegistryEntryAddedCallback<T>> event(Registry<T> registry) {
        return kiln.RegistryEvents.added(registry);
    }
}
