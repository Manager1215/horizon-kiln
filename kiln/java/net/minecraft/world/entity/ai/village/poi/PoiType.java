package net.minecraft.world.entity.ai.village.poi;

import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.core.Holder;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Kiln's stand-in for {@code PoiType}: a point of interest's block states, tickets and range. Its states are never
 * null (D-254): a mod walks them at start (VillagersPlus).
 */
public record PoiType(Set<BlockState> matchingStates, int maxTickets, int validRange) {
    public static final Predicate<Holder<PoiType>> NONE = type -> false;

    public PoiType {
        matchingStates = matchingStates == null ? Set.of() : Set.copyOf(matchingStates);
    }

    public boolean is(BlockState state) {
        return matchingStates.contains(state);
    }
}
