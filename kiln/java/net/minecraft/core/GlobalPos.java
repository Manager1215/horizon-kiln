package net.minecraft.core;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

/**
 * Kiln's stand-in for {@code GlobalPos}: a block's place in a dimension, as the game's record (its equality and hash
 * a record's), saved as {@code {dimension, pos}} and sent as the dimension's id then the place (Waystones keeps its
 * waystones by it, D-330).
 */
public record GlobalPos(ResourceKey<Level> dimension, BlockPos pos) {
    public static final com.mojang.serialization.MapCodec<GlobalPos> MAP_CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Level.RESOURCE_KEY_CODEC.fieldOf("dimension").forGetter(GlobalPos::dimension),
            BlockPos.CODEC.fieldOf("pos").forGetter(GlobalPos::pos)).apply(i, GlobalPos::new));
    public static final Codec<GlobalPos> CODEC = MAP_CODEC.codec();
    public static final net.minecraft.network.codec.StreamCodec<io.netty.buffer.ByteBuf, GlobalPos> STREAM_CODEC =
            net.minecraft.network.codec.StreamCodec.composite(ResourceKey.streamCodec(Registries.DIMENSION),
                    GlobalPos::dimension, BlockPos.STREAM_CODEC, GlobalPos::pos, GlobalPos::new);

    public static GlobalPos of(ResourceKey<Level> dimension, BlockPos pos) {
        return new GlobalPos(dimension, pos);
    }

    @Override
    public String toString() {
        return dimension + " " + pos;
    }
}
