package net.minecraft.world.entity.npc.villager;

import com.google.common.collect.ImmutableSet;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectMaps;
import java.util.function.Predicate;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.trading.TradeSet;
import net.minecraft.world.level.block.Block;

/**
 * Kiln's stand-in for {@code VillagerProfession}: the game's fifteen professions by their keys, each registered in
 * {@code BuiltInRegistries.VILLAGER_PROFESSION} with its name, so a mod's {@code lookupOrThrow(VILLAGER_PROFESSION)
 * .getOrThrow(LIBRARIAN)} gives the game's holder (D-247). What a profession does (its job sites, trades, sound) is the
 * game's: here it holds none of it.
 */
public record VillagerProfession(Component name, Predicate<Holder<PoiType>> heldJobSite,
        Predicate<Holder<PoiType>> acquirableJobSite, ImmutableSet<Item> requestedItems,
        ImmutableSet<Block> secondaryPoi, net.minecraft.sounds.SoundEvent workSound,
        Int2ObjectMap<ResourceKey<TradeSet>> tradeSetsByLevel) {
    public static final ResourceKey<VillagerProfession> NONE = register("none");
    public static final ResourceKey<VillagerProfession> ARMORER = register("armorer");
    public static final ResourceKey<VillagerProfession> BUTCHER = register("butcher");
    public static final ResourceKey<VillagerProfession> CARTOGRAPHER = register("cartographer");
    public static final ResourceKey<VillagerProfession> CLERIC = register("cleric");
    public static final ResourceKey<VillagerProfession> FARMER = register("farmer");
    public static final ResourceKey<VillagerProfession> FISHERMAN = register("fisherman");
    public static final ResourceKey<VillagerProfession> FLETCHER = register("fletcher");
    public static final ResourceKey<VillagerProfession> LEATHERWORKER = register("leatherworker");
    public static final ResourceKey<VillagerProfession> LIBRARIAN = register("librarian");
    public static final ResourceKey<VillagerProfession> MASON = register("mason");
    public static final ResourceKey<VillagerProfession> NITWIT = register("nitwit");
    public static final ResourceKey<VillagerProfession> SHEPHERD = register("shepherd");
    public static final ResourceKey<VillagerProfession> TOOLSMITH = register("toolsmith");
    public static final ResourceKey<VillagerProfession> WEAPONSMITH = register("weaponsmith");

    /** The game's profession {@code id}, its name the game's translation key. */
    private static ResourceKey<VillagerProfession> register(String id) {
        ResourceKey<VillagerProfession> key = ResourceKey.create(Registries.VILLAGER_PROFESSION,
                Identifier.withDefaultNamespace(id));
        Registry.registerForHolder(BuiltInRegistries.VILLAGER_PROFESSION, key, new VillagerProfession(
                Component.translatable("entity.minecraft.villager." + id), holder -> false, holder -> false,
                ImmutableSet.of(), ImmutableSet.of(), null, Int2ObjectMaps.emptyMap()));
        return key;
    }

    /** The game's bootstrap: Kiln's entries are registered as this class initializes; the default, none. */
    public static VillagerProfession bootstrap(Registry<VillagerProfession> registry) {
        return registry.getValue(NONE.identifier());
    }

    @Override
    public String toString() {
        return name.getString();
    }
}
