package net.minecraft.server;

/**
 * Kiln's stand-in for {@code ReloadableServerRegistries}: the server's registries as data packs reload them; Kiln's
 * are the game's, as {@link net.minecraft.core.RegistryAccess#KILN} has them (Fzzy Config's join listener looks them up).
 */
public class ReloadableServerRegistries {
    public ReloadableServerRegistries() {}

    public static record LoadResult(net.minecraft.core.LayeredRegistryAccess<net.minecraft.server.RegistryLayer> layers,
            net.minecraft.core.HolderLookup.Provider lookupWithUpdatedTags) {
    }

    /** The registries after a reload: their lookup, and the loot tables by key. */
    public static class Holder {
        /**
         * Kiln's one holder, the server's: Kiln's registries, and the loot tables as a registry of their own, every
         * table of the game's data and the mods' (D-341: Advanced Loot Info lists them all).
         */
        static final Holder KILN = new Holder(new net.minecraft.core.RegistryAccess.Frozen() {
            @Override
            @SuppressWarnings("unchecked")
            public <E> java.util.Optional<net.minecraft.core.Registry<E>> lookup(
                    net.minecraft.resources.ResourceKey<? extends net.minecraft.core.Registry<? extends E>> key) {
                if (key.equals(net.minecraft.core.registries.Registries.LOOT_TABLE)) {
                    return java.util.Optional.of((net.minecraft.core.Registry<E>) (Object) kiln.GameLoot.registry());
                }
                return net.minecraft.core.RegistryAccess.KILN.lookup(key);
            }
        });

        private final net.minecraft.core.HolderLookup.Provider lookup;

        public Holder(net.minecraft.core.HolderLookup.Provider lookup) {
            this.lookup = lookup;
        }

        protected Holder() {
            this(net.minecraft.core.RegistryAccess.KILN);
        }

        public net.minecraft.core.HolderLookup.Provider lookup() {
            return lookup;
        }

        public net.minecraft.world.level.storage.loot.LootTable getLootTable(
                net.minecraft.resources.ResourceKey<net.minecraft.world.level.storage.loot.LootTable> key) {
            // The game's tables read from its data and the mods' (D-341), for a recipe viewer.
            return kiln.GameLoot.table(key);
        }
    }
}
