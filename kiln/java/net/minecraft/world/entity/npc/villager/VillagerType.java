package net.minecraft.world.entity.npc.villager;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;

/**
 * Kiln's stand-in for {@code VillagerType}: the seven types' keys, and which biome gives which (D-254). {@code BY_BIOME}
 * is the game's mutable map: a mod puts its own biomes in it at start (Biomes O' Plenty).
 */
public class VillagerType {
    public static final ResourceKey<VillagerType> DESERT = key("desert");
    public static final ResourceKey<VillagerType> JUNGLE = key("jungle");
    public static final ResourceKey<VillagerType> PLAINS = key("plains");
    public static final ResourceKey<VillagerType> SAVANNA = key("savanna");
    public static final ResourceKey<VillagerType> SNOW = key("snow");
    public static final ResourceKey<VillagerType> SWAMP = key("swamp");
    public static final ResourceKey<VillagerType> TAIGA = key("taiga");
    public static final Map<ResourceKey<Biome>, ResourceKey<VillagerType>> BY_BIOME = new HashMap<>();

    static {
        put(DESERT, "badlands", "desert", "eroded_badlands", "wooded_badlands");
        put(JUNGLE, "bamboo_jungle", "jungle", "sparse_jungle");
        put(SAVANNA, "savanna_plateau", "savanna", "windswept_savanna");
        put(SNOW, "deep_frozen_ocean", "frozen_ocean", "frozen_river", "ice_spikes", "snowy_beach", "snowy_plains");
        put(SWAMP, "mangrove_swamp", "swamp");
        put(TAIGA, "snowy_slopes", "snowy_taiga", "grove", "taiga", "windswept_forest", "windswept_gravelly_hills",
                "windswept_hills", "old_growth_spruce_taiga", "old_growth_pine_taiga");
    }

    public VillagerType() {}

    private static ResourceKey<VillagerType> key(String name) {
        return ResourceKey.create(Registries.VILLAGER_TYPE, Identifier.withDefaultNamespace(name));
    }

    private static void put(ResourceKey<VillagerType> type, String... biomes) {
        for (String biome : biomes) {
            BY_BIOME.put(ResourceKey.create(Registries.BIOME, Identifier.withDefaultNamespace(biome)), type);
        }
    }

    public static VillagerType bootstrap(Registry<VillagerType> registry) {
        VillagerType plains = null;
        for (ResourceKey<VillagerType> key : new ResourceKey[] {DESERT, JUNGLE, PLAINS, SAVANNA, SNOW, SWAMP, TAIGA}) {
            VillagerType type = Registry.register(registry, key, new VillagerType());
            if (key == PLAINS) {
                plains = type;
            }
        }
        return plains;
    }

    /** The type a biome's villagers are: by {@code BY_BIOME}, plains for any other. */
    public static ResourceKey<VillagerType> byBiome(Holder<Biome> biome) {
        return biome.unwrapKey().map(BY_BIOME::get).orElse(PLAINS);
    }
}
