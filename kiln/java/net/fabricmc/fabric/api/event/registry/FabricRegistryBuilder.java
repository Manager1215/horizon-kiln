package net.fabricmc.fabric.api.event.registry;

import net.minecraft.core.DefaultedMappedRegistry;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.WritableRegistry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;

/**
 * Kiln's stand-in for the Fabric API's {@code FabricRegistryBuilder}: a mod's own registry, made as the game's
 * {@code MappedRegistry} (or {@code DefaultedMappedRegistry}) and put in the registry of registries, so
 * {@code BuiltInRegistries.REGISTRY.getValue(key)} finds it as in the game. Lithostitched, Puzzles Lib and Combat+
 * make theirs at start. The attributes (synced, persisted) are kept and change nothing: Kiln has no client to sync
 * to and saves no registry ids.
 */
public final class FabricRegistryBuilder<T, R extends WritableRegistry<T>> {
    private final R registry;
    private final java.util.EnumSet<RegistryAttribute> attributes = java.util.EnumSet.noneOf(RegistryAttribute.class);

    private FabricRegistryBuilder(R registry) {
        this.registry = registry;
    }

    public static <T, R extends WritableRegistry<T>> FabricRegistryBuilder<T, R> from(R registry) {
        return new FabricRegistryBuilder<>(registry);
    }

    public static <T> FabricRegistryBuilder<T, MappedRegistry<T>> create(ResourceKey<Registry<T>> key) {
        return from(new MappedRegistry<>(key));
    }

    public static <T> FabricRegistryBuilder<T, DefaultedMappedRegistry<T>> createDefaulted(ResourceKey<Registry<T>> key,
            Identifier defaultId) {
        return from(new DefaultedMappedRegistry<>(defaultId.toString(), key));
    }

    /** The old form, by the entries' class and the registry's id. */
    public static <T> FabricRegistryBuilder<T, MappedRegistry<T>> create(Class<T> type, Identifier id) {
        return create(ResourceKey.createRegistryKey(id));
    }

    public static <T> FabricRegistryBuilder<T, DefaultedMappedRegistry<T>> createDefaulted(Class<T> type, Identifier id,
            Identifier defaultId) {
        return createDefaulted(ResourceKey.createRegistryKey(id), defaultId);
    }

    public FabricRegistryBuilder<T, R> attribute(RegistryAttribute attribute) {
        attributes.add(attribute);
        return this;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public R buildAndRegister() {
        Registry root = BuiltInRegistries.REGISTRY;
        Identifier id = registry.key().identifier();
        if (root.containsKey(id)) {
            throw new IllegalStateException("Attempted to register a duplicate registry " + id);
        }
        Registry.register(root, id, registry);
        return registry;
    }
}
