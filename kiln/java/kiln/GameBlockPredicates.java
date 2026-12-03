package kiln;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Vec3i;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.registries.codec.RegistryCodecs;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.blockpredicates.BlockPredicate;
import net.minecraft.world.level.levelgen.blockpredicates.BlockPredicateType;
import net.minecraft.world.level.material.Fluid;

/**
 * The game's block predicates (D-343): the types a world's data names ({@code matching_blocks}, {@code matching_block_tag},
 * {@code matching_fluids}, {@code solid}, {@code replaceable}, {@code has_sturdy_face}, {@code would_survive},
 * {@code all_of}, {@code any_of}, {@code not}, {@code true}), read by the codec of {@link BlockPredicate}. Kiln has no
 * world generation of its own, so a test is only asked by a mod's Java; the ones that need a world Kiln doesn't have
 * (sturdy faces, whether a block would survive) answer yes.
 */
public final class GameBlockPredicates {
    private static boolean registered;

    private GameBlockPredicates() {}

    /** The game's types, put in the block predicate registry once. */
    public static synchronized void registerTypes() {
        if (registered) {
            return;
        }
        registered = true;
        type("matching_blocks", MatchingBlocks.CODEC);
        type("matching_block_tag", MatchingBlockTag.CODEC);
        type("matching_fluids", MatchingFluids.CODEC);
        type("has_sturdy_face", HasSturdyFace.CODEC);
        type("solid", Solid.CODEC);
        type("replaceable", Replaceable.CODEC);
        type("would_survive", WouldSurvive.CODEC);
        type("all_of", AllOf.CODEC);
        type("any_of", AnyOf.CODEC);
        type("not", Not.CODEC);
        type("true", TrueTest.CODEC);
    }

    private static <P extends BlockPredicate> void type(String name, MapCodec<P> codec) {
        Identifier id = Identifier.withDefaultNamespace(name);
        if (BuiltInRegistries.BLOCK_PREDICATE_TYPE.containsKey(id)) {
            return;
        }
        net.minecraft.core.Registry.register(BuiltInRegistries.BLOCK_PREDICATE_TYPE, id, (BlockPredicateType<P>) () -> codec);
    }

    public static HolderSet<Block> blockSet(List<Block> blocks) {
        return HolderSet.direct(blocks.stream().map(Block::builtInRegistryHolder).map(h -> (net.minecraft.core.Holder<Block>) h).toList());
    }

    public static HolderSet<Fluid> fluidSet(List<Fluid> fluids) {
        return HolderSet.direct(fluids.stream().map(Fluid::builtInRegistryHolder).map(h -> (net.minecraft.core.Holder<Fluid>) h).toList());
    }

    /** A block state as {@code Name} and {@code Properties}: the block's own state, whose properties Kiln doesn't read here. */
    private static final Codec<BlockState> STATE = RecordCodecBuilder.create(i -> i.group(
            BuiltInRegistries.BLOCK.byNameCodec().fieldOf("Name").forGetter(BlockState::getBlock),
            com.mojang.serialization.Codec.PASSTHROUGH.optionalFieldOf("Properties")
                    .forGetter(state -> java.util.Optional.empty()))
            .apply(i, (block, properties) -> block.defaultBlockState()));

    /** A block tag as the data writes it: its id, with or without the {@code #}. */
    private static final Codec<TagKey<Block>> BLOCK_TAG = Codec.STRING.comapFlatMap(text -> {
        Identifier id = Identifier.tryParse(text.startsWith("#") ? text.substring(1) : text);
        return id == null ? com.mojang.serialization.DataResult.<TagKey<Block>>error(() -> "Not a tag id: " + text)
                : com.mojang.serialization.DataResult.success(TagKey.create(Registries.BLOCK, id));
    }, tag -> tag.location().toString());

    private static final MapCodec<Vec3i> OFFSET = Vec3i.offsetCodec(16).optionalFieldOf("offset", Vec3i.ZERO);

    private static BlockPos at(Vec3i offset, BlockPos pos) {
        return pos.offset(offset.getX(), offset.getY(), offset.getZ());
    }

    private static BlockPredicateType<?> typeOf(String name) {
        registerTypes();
        return BuiltInRegistries.BLOCK_PREDICATE_TYPE.getValue(Identifier.withDefaultNamespace(name));
    }

    public record MatchingBlocks(Vec3i offset, HolderSet<Block> blocks) implements BlockPredicate {
        static final MapCodec<MatchingBlocks> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                OFFSET.forGetter(MatchingBlocks::offset),
                RegistryCodecs.holderSet(Registries.BLOCK).fieldOf("blocks").forGetter(MatchingBlocks::blocks))
                .apply(i, MatchingBlocks::new));

        public BlockPredicateType<?> type() {
            return typeOf("matching_blocks");
        }

        public boolean test(LevelAccessor level, BlockPos pos) {
            return blocks.contains(level.getBlockState(at(offset, pos)).getBlock().builtInRegistryHolder());
        }
    }

    public record MatchingBlockTag(Vec3i offset, TagKey<Block> tag) implements BlockPredicate {
        static final MapCodec<MatchingBlockTag> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                OFFSET.forGetter(MatchingBlockTag::offset),
                BLOCK_TAG.fieldOf("tag").forGetter(MatchingBlockTag::tag))
                .apply(i, MatchingBlockTag::new));

        public BlockPredicateType<?> type() {
            return typeOf("matching_block_tag");
        }

        public boolean test(LevelAccessor level, BlockPos pos) {
            return level.getBlockState(at(offset, pos)).is(tag);
        }
    }

    public record MatchingFluids(Vec3i offset, HolderSet<Fluid> fluids) implements BlockPredicate {
        static final MapCodec<MatchingFluids> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                OFFSET.forGetter(MatchingFluids::offset),
                RegistryCodecs.holderSet(Registries.FLUID).fieldOf("fluids").forGetter(MatchingFluids::fluids))
                .apply(i, MatchingFluids::new));

        public BlockPredicateType<?> type() {
            return typeOf("matching_fluids");
        }

        public boolean test(LevelAccessor level, BlockPos pos) {
            return fluids.contains(level.getFluidState(at(offset, pos)).getType().builtInRegistryHolder());
        }
    }

    public record HasSturdyFace(Vec3i offset, Direction direction) implements BlockPredicate {
        static final MapCodec<HasSturdyFace> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                OFFSET.forGetter(HasSturdyFace::offset),
                Direction.CODEC.fieldOf("direction").forGetter(HasSturdyFace::direction))
                .apply(i, HasSturdyFace::new));

        public BlockPredicateType<?> type() {
            return typeOf("has_sturdy_face");
        }

        public boolean test(LevelAccessor level, BlockPos pos) {
            return true;
        }
    }

    public record Solid(Vec3i offset) implements BlockPredicate {
        static final MapCodec<Solid> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                OFFSET.forGetter(Solid::offset)).apply(i, Solid::new));

        public BlockPredicateType<?> type() {
            return typeOf("solid");
        }

        public boolean test(LevelAccessor level, BlockPos pos) {
            return level.getBlockState(at(offset, pos)).isSolid();
        }
    }

    public record Replaceable(Vec3i offset) implements BlockPredicate {
        static final MapCodec<Replaceable> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                OFFSET.forGetter(Replaceable::offset)).apply(i, Replaceable::new));

        public BlockPredicateType<?> type() {
            return typeOf("replaceable");
        }

        public boolean test(LevelAccessor level, BlockPos pos) {
            return level.getBlockState(at(offset, pos)).canBeReplaced();
        }
    }

    public record WouldSurvive(Vec3i offset, BlockState state) implements BlockPredicate {
        static final MapCodec<WouldSurvive> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                OFFSET.forGetter(WouldSurvive::offset),
                STATE.fieldOf("state").forGetter(WouldSurvive::state))
                .apply(i, WouldSurvive::new));

        public BlockPredicateType<?> type() {
            return typeOf("would_survive");
        }

        public boolean test(LevelAccessor level, BlockPos pos) {
            return true;
        }
    }

    public record AllOf(List<BlockPredicate> predicates) implements BlockPredicate {
        static final MapCodec<AllOf> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Codec.lazyInitialized(() -> BlockPredicate.CODEC).listOf().fieldOf("predicates").forGetter(AllOf::predicates))
                .apply(i, AllOf::new));

        public BlockPredicateType<?> type() {
            return typeOf("all_of");
        }

        public boolean test(LevelAccessor level, BlockPos pos) {
            return predicates.stream().allMatch(p -> p.test(level, pos));
        }
    }

    public record AnyOf(List<BlockPredicate> predicates) implements BlockPredicate {
        static final MapCodec<AnyOf> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Codec.lazyInitialized(() -> BlockPredicate.CODEC).listOf().fieldOf("predicates").forGetter(AnyOf::predicates))
                .apply(i, AnyOf::new));

        public BlockPredicateType<?> type() {
            return typeOf("any_of");
        }

        public boolean test(LevelAccessor level, BlockPos pos) {
            return predicates.stream().anyMatch(p -> p.test(level, pos));
        }
    }

    public record Not(BlockPredicate predicate) implements BlockPredicate {
        static final MapCodec<Not> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Codec.lazyInitialized(() -> BlockPredicate.CODEC).fieldOf("predicate").forGetter(Not::predicate))
                .apply(i, Not::new));

        public BlockPredicateType<?> type() {
            return typeOf("not");
        }

        public boolean test(LevelAccessor level, BlockPos pos) {
            return !predicate.test(level, pos);
        }
    }

    public static final class TrueTest implements BlockPredicate {
        public static final TrueTest INSTANCE = new TrueTest();
        static final MapCodec<TrueTest> CODEC = MapCodec.unit(INSTANCE);

        public BlockPredicateType<?> type() {
            return typeOf("true");
        }

        public boolean test(LevelAccessor level, BlockPos pos) {
            return true;
        }
    }
}
