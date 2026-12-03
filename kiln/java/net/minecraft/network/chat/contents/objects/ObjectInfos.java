package net.minecraft.network.chat.contents.objects;

import com.mojang.serialization.MapCodec;
import net.minecraft.util.ExtraCodecs;

/**
 * Kiln's stand-in for {@code ObjectInfos}: the kinds of object a chat component can hold (a sprite, a player's head),
 * by id. A mod adds its own to the mapper at start (Tooltip Insights), so the mapper is one that takes entries, not null.
 */
public class ObjectInfos {
    public static final ExtraCodecs.LateBoundIdMapper<String, MapCodec<? extends ObjectInfo>> ID_MAPPER =
            new ExtraCodecs.LateBoundIdMapper<>();

    public ObjectInfos() {}
}
