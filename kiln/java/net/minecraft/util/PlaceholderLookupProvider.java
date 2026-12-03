package net.minecraft.util;

import com.mojang.serialization.DynamicOps;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.RegistryOps;

/**
 * Kiln's stand-in for {@code PlaceholderLookupProvider}: registry ops over {@code context} for reading data before the
 * registries are final (D-345: Controlify reads its rule sets through it). Kiln makes no placeholder holders: what
 * the context lacks is not there.
 */
public class PlaceholderLookupProvider {
    private final HolderLookup.Provider context;

    public PlaceholderLookupProvider(HolderLookup.Provider context) {
        this.context = context;
    }

    public <V> RegistryOps<V> createSerializationContext(DynamicOps<V> ops) {
        return RegistryOps.create(ops, context);
    }

    public boolean hasRegisteredPlaceholders() {
        return false;
    }

    public net.minecraft.util.RegistryContextSwapper createSwapper() { kiln.Missing.called("net.minecraft.util.PlaceholderLookupProvider.createSwapper"); return null; }

    protected PlaceholderLookupProvider() {
        this(null);
    }
}
