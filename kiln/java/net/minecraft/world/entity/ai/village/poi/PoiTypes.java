package net.minecraft.world.entity.ai.village.poi;

import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Kiln's stand-in for {@code PoiTypes}: the game's point-of-interest keys, and a mod's own types registered with their
 * block states (D-314). The game's own types live in Horizon; this table holds the ones mods register, so a mod that
 * looks its type up by key, or a type by one of its states, finds it (VillagersPlus, Magnum Torch through Puzzles Lib).
 */
public class PoiTypes {
    public static final ResourceKey<PoiType> ARMORER = key("armorer");
    public static final ResourceKey<PoiType> BUTCHER = key("butcher");
    public static final ResourceKey<PoiType> CARTOGRAPHER = key("cartographer");
    public static final ResourceKey<PoiType> CLERIC = key("cleric");
    public static final ResourceKey<PoiType> FARMER = key("farmer");
    public static final ResourceKey<PoiType> FISHERMAN = key("fisherman");
    public static final ResourceKey<PoiType> FLETCHER = key("fletcher");
    public static final ResourceKey<PoiType> LEATHERWORKER = key("leatherworker");
    public static final ResourceKey<PoiType> LIBRARIAN = key("librarian");
    public static final ResourceKey<PoiType> MASON = key("mason");
    public static final ResourceKey<PoiType> SHEPHERD = key("shepherd");
    public static final ResourceKey<PoiType> TOOLSMITH = key("toolsmith");
    public static final ResourceKey<PoiType> WEAPONSMITH = key("weaponsmith");
    public static final ResourceKey<PoiType> HOME = key("home");
    public static final ResourceKey<PoiType> MEETING = key("meeting");
    public static final ResourceKey<PoiType> BEEHIVE = key("beehive");
    public static final ResourceKey<PoiType> BEE_NEST = key("bee_nest");
    public static final ResourceKey<PoiType> NETHER_PORTAL = key("nether_portal");
    public static final ResourceKey<PoiType> LODESTONE = key("lodestone");
    public static final ResourceKey<PoiType> LIGHTNING_ROD = key("lightning_rod");
    public static final Map<BlockState, Holder<PoiType>> TYPE_BY_STATE = new HashMap<>();

    public PoiTypes() {}

    private static ResourceKey<PoiType> key(String name) {
        return ResourceKey.create(Registries.POINT_OF_INTEREST_TYPE, Identifier.withDefaultNamespace(name));
    }

    /** Every state of {@code block}, as the game's own types take them. */
    public static Set<BlockState> getBlockStates(Block block) {
        return new LinkedHashSet<>(block.getStateDefinition().getPossibleStates());
    }

    public static PoiType register(Registry<PoiType> registry, ResourceKey<PoiType> key, Set<BlockState> states,
                                   int maxTickets, int validRange) {
        PoiType type = new PoiType(states, maxTickets, validRange);
        Holder.Reference<PoiType> holder = Registry.registerForHolder(registry, key, type);
        registerBlockStates(holder, type.matchingStates());
        return type;
    }

    private static void registerBlockStates(Holder<PoiType> type, Set<BlockState> states) {
        for (BlockState state : states) {
            TYPE_BY_STATE.putIfAbsent(state, type);
        }
    }

    public static Optional<Holder<PoiType>> forState(BlockState state) {
        Holder<PoiType> type = TYPE_BY_STATE.get(state);
        if (type != null) return Optional.of(type);
        for (PoiType poi : BuiltInRegistries.POINT_OF_INTEREST_TYPE) {  // a type registered past register() (PoiHelper)
            if (poi.is(state)) return Optional.of(BuiltInRegistries.POINT_OF_INTEREST_TYPE.wrapAsHolder(poi));
        }
        return Optional.empty();
    }

    public static boolean hasPoi(BlockState state) {
        return forState(state).isPresent();
    }
}
