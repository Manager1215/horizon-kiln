package net.fabricmc.fabric.api.object.builder.v1.world.poi;

import java.util.LinkedHashSet;
import java.util.Set;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Kiln's stand-in for Fabric API's {@code PoiHelper}: a mod's point of interest, registered with its states (D-254). */
public class PoiHelper {
    protected PoiHelper() {}

    public static PoiType register(Identifier id, int maxTickets, int validRange, Block... blocks) {
        Set<BlockState> states = new LinkedHashSet<>();
        for (Block block : blocks) {
            states.addAll(block.getStateDefinition().getPossibleStates());
        }
        return register(id, maxTickets, validRange, states);
    }

    public static PoiType register(Identifier id, int maxTickets, int validRange, Iterable<BlockState> states) {
        Set<BlockState> all = new LinkedHashSet<>();
        states.forEach(all::add);
        return Registry.register(BuiltInRegistries.POINT_OF_INTEREST_TYPE, id, new PoiType(all, maxTickets, validRange));
    }
}
