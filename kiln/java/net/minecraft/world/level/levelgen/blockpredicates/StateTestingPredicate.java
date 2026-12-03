package net.minecraft.world.level.levelgen.blockpredicates;

import com.mojang.datafixers.Products;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Vec3i;

/**
 * Kiln's stand-in for {@code StateTestingPredicate}: a block predicate that tests the block state at an offset. The
 * mods' predicates (Lithostitched's) build their codecs on {@link #stateTestingCodec} in a static field (D-272); Kiln has
 * no world generation of its own, so a predicate is never asked about a block.
 */
public abstract class StateTestingPredicate implements BlockPredicate {
    public Vec3i offset;

    protected StateTestingPredicate(Vec3i offset) {
        this.offset = offset;
    }

    protected StateTestingPredicate() {
        this(Vec3i.ZERO);
    }

    /** The {@code offset} field every state testing predicate's codec starts with. */
    protected static <P extends StateTestingPredicate> Products.P1<RecordCodecBuilder.Mu<P>, Vec3i> stateTestingCodec(
            RecordCodecBuilder.Instance<P> instance) {
        return instance.group(Vec3i.offsetCodec(16).optionalFieldOf("offset", Vec3i.ZERO).forGetter(p -> p.offset));
    }

    public boolean test(net.minecraft.world.level.LevelAccessor level, net.minecraft.core.BlockPos pos) {
        return false;
    }
}
