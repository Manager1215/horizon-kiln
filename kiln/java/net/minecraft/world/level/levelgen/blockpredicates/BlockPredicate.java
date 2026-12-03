package net.minecraft.world.level.levelgen.blockpredicates;

import com.mojang.serialization.Codec;
import java.util.List;
import java.util.function.BiPredicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Directional;
import net.minecraft.core.Vec3i;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluid;

/**
 * Kiln's stand-in for {@code BlockPredicate}: a test of the block (or fluid) at a position, as world generation and
 * the mods' block definitions write one (WorldWeaver's {@code survives_on}). Its codec reads the game's types and any
 * a mod registered; the predicates are {@link kiln.GameBlockPredicates} (D-343).
 */
public interface BlockPredicate extends BiPredicate<LevelAccessor, BlockPos> {
    Codec<BlockPredicate> CODEC = Codec.lazyInitialized(() -> {
        kiln.GameBlockPredicates.registerTypes();
        return net.minecraft.resources.Identifier.CODEC.<BlockPredicateType<?>>comapFlatMap(id ->
                        BuiltInRegistries.BLOCK_PREDICATE_TYPE.containsKey(id)
                                ? com.mojang.serialization.DataResult.success(BuiltInRegistries.BLOCK_PREDICATE_TYPE.getValue(id))
                                : com.mojang.serialization.DataResult.error(() -> "Unknown block predicate type: " + id),
                        BuiltInRegistries.BLOCK_PREDICATE_TYPE::getKey)
                .dispatch(BlockPredicate::type, BlockPredicateType::codec);
    });
    BlockPredicate ONLY_IN_AIR_PREDICATE = matchesBlocks(Blocks.AIR);
    BlockPredicate ONLY_IN_AIR_OR_WATER_PREDICATE = anyOf(matchesBlocks(Blocks.AIR), matchesFluids(
            net.minecraft.world.level.material.Fluids.WATER, net.minecraft.world.level.material.Fluids.FLOWING_WATER));

    BlockPredicateType<?> type();

    static BlockPredicate allOf(List<BlockPredicate> predicates) {
        return new kiln.GameBlockPredicates.AllOf(predicates);
    }

    static BlockPredicate allOf(BlockPredicate... predicates) {
        return allOf(List.of(predicates));
    }

    static BlockPredicate allOf(BlockPredicate first, BlockPredicate second) {
        return allOf(List.of(first, second));
    }

    static BlockPredicate anyOf(List<BlockPredicate> predicates) {
        return new kiln.GameBlockPredicates.AnyOf(predicates);
    }

    static BlockPredicate anyOf(BlockPredicate... predicates) {
        return anyOf(List.of(predicates));
    }

    static BlockPredicate anyOf(BlockPredicate first, BlockPredicate second) {
        return anyOf(List.of(first, second));
    }

    static BlockPredicate matchesBlocks(Vec3i offset, List<Block> blocks) {
        return new kiln.GameBlockPredicates.MatchingBlocks(offset, kiln.GameBlockPredicates.blockSet(blocks));
    }

    static BlockPredicate matchesBlocks(Directional offset, Block... blocks) {
        return matchesBlocks(offset.getStep(), List.of(blocks));
    }

    static BlockPredicate matchesBlocks(Block... blocks) {
        return matchesBlocks(Vec3i.ZERO, List.of(blocks));
    }

    static BlockPredicate matchesTag(Vec3i offset, TagKey<Block> tag) {
        return new kiln.GameBlockPredicates.MatchingBlockTag(offset, tag);
    }

    static BlockPredicate matchesTag(Directional offset, TagKey<Block> tag) {
        return matchesTag(offset.getStep(), tag);
    }

    static BlockPredicate matchesTag(TagKey<Block> tag) {
        return matchesTag(Vec3i.ZERO, tag);
    }

    static BlockPredicate matchesFluids(Vec3i offset, List<Fluid> fluids) {
        return new kiln.GameBlockPredicates.MatchingFluids(offset, kiln.GameBlockPredicates.fluidSet(fluids));
    }

    static BlockPredicate matchesFluids(Fluid... fluids) {
        return matchesFluids(Vec3i.ZERO, List.of(fluids));
    }

    static BlockPredicate not(BlockPredicate predicate) {
        return new kiln.GameBlockPredicates.Not(predicate);
    }

    static BlockPredicate replaceable(Vec3i offset) {
        return new kiln.GameBlockPredicates.Replaceable(offset);
    }

    static BlockPredicate replaceable() {
        return replaceable(Vec3i.ZERO);
    }

    static BlockPredicate wouldSurvive(Vec3i offset, net.minecraft.world.level.block.state.BlockState state) {
        return new kiln.GameBlockPredicates.WouldSurvive(offset, state);
    }

    static BlockPredicate wouldSurvive(Block block) {
        return wouldSurvive(Vec3i.ZERO, block.defaultBlockState());
    }

    static BlockPredicate hasSturdyFace(Vec3i offset, Direction face) {
        return new kiln.GameBlockPredicates.HasSturdyFace(offset, face);
    }

    static BlockPredicate hasSturdyFace(Direction face) {
        return hasSturdyFace(Vec3i.ZERO, face);
    }

    static BlockPredicate solid(Vec3i offset) {
        return new kiln.GameBlockPredicates.Solid(offset);
    }

    static BlockPredicate solid() {
        return solid(Vec3i.ZERO);
    }

    static BlockPredicate alwaysTrue() {
        return kiln.GameBlockPredicates.TrueTest.INSTANCE;
    }

    default boolean test(LevelAccessor level, BlockPos pos) {
        return false;
    }
}
