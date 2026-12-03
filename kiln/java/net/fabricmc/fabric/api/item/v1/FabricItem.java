// Kiln's stand-in for a Fabric API interface the Fabric API injects into a game class (D-346): its names and
// signatures, with simple bodies where Kiln can give the behaviour.

package net.fabricmc.fabric.api.item.v1;

import net.minecraft.core.Holder;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.enchantment.Enchantment;

/** What the Fabric API adds to {@link Item}. */
public interface FabricItem {
    /** Whether the hand's item plays its update animation when only its components changed: it does by default. */
    default boolean allowComponentsUpdateAnimation(Player player, InteractionHand hand, ItemStack oldStack,
            ItemStack newStack) {
        return true;
    }

    /** Whether breaking a block goes on when the held stack's components change: it doesn't by default. */
    default boolean allowContinuingBlockBreaking(Player player, ItemStack oldStack, ItemStack newStack) {
        return false;
    }

    /** The stack left in the grid after crafting with {@code stack}: the item's own remainder. */
    default ItemStackTemplate getCraftingRemainder(ItemStack stack) {
        return ((Item) this).getCraftingRemainder();
    }

    /** Whether {@code enchantment} can go on {@code stack}: its primary items at a table, any it supports otherwise. */
    default boolean canBeEnchantedWith(ItemStack stack, Holder<Enchantment> enchantment, EnchantingContext context) {
        return context == EnchantingContext.PRIMARY ? enchantment.value().isPrimaryItem(stack)
                : enchantment.value().canEnchant(stack);
    }

    /** The namespace of the mod that made the item: its id's. */
    default String getCreatorNamespace(ItemStack stack) {
        return ((Item) this).kiln$id().getNamespace();
    }
}
