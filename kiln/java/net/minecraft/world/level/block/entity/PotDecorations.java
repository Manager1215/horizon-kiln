package net.minecraft.world.level.block.entity;

import java.util.Optional;
import net.minecraft.world.item.ItemStackTemplate;

/**
 * Kiln's stand-in for {@code PotDecorations}: the four sherds of a decorated pot, each side's or none (D-281). The
 * empty one has no sherd on any side, as the game's (Lootr's pot reads it at start).
 */
public record PotDecorations(Optional<ItemStackTemplate> back, Optional<ItemStackTemplate> left,
        Optional<ItemStackTemplate> right, Optional<ItemStackTemplate> front)
        implements net.minecraft.world.item.component.TooltipProvider {
    public static final PotDecorations EMPTY = new PotDecorations(Optional.empty(), Optional.empty(), Optional.empty(),
            Optional.empty());
    public static final com.mojang.serialization.Codec<PotDecorations> CODEC =
            kiln.Constants.codec("net.minecraft.world.level.block.entity.PotDecorations.CODEC");

    public PotDecorations {
        back = back == null ? Optional.empty() : back;
        left = left == null ? Optional.empty() : left;
        right = right == null ? Optional.empty() : right;
        front = front == null ? Optional.empty() : front;
    }

    /** The sherds' tooltip lines: the game writes them (Horizon draws the pot's tooltip). */
    @Override
    public void addToTooltip(net.minecraft.world.item.Item.TooltipContext context,
            java.util.function.Consumer<net.minecraft.network.chat.Component> lines, net.minecraft.world.item.TooltipFlag flag,
            net.minecraft.core.component.DataComponentGetter components) {}
}
