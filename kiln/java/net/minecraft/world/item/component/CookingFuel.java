package net.minecraft.world.item.component;

import net.minecraft.world.level.storage.loot.providers.number.floats.ResolvableFloat;
import net.minecraft.world.level.storage.loot.providers.number.ints.ResolvableInt;

/**
 * Kiln's stand-in for {@code CookingFuel}, an item's {@code minecraft:cooking_fuel} component: how long it burns in a
 * furnace, and how fast it cooks there. Kiln gets a game item's from the game ({@code kiln.Recipes}).
 */
public record CookingFuel(ResolvableInt burnTime, ResolvableFloat speedMultiplier) {
    /** The game's other constructor: the burn time and speed as keys of its number files (Better Nether's and BCLib's fuels, D-314, D-328). */
    public CookingFuel(net.minecraft.resources.ResourceKey<net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProvider> burnTime,
                       net.minecraft.resources.ResourceKey<net.minecraft.world.level.storage.loot.providers.number.floats.ContextFloatProvider> speedMultiplier) {
        this(ResolvableInt.fromKey(burnTime), ResolvableFloat.fromKey(speedMultiplier));
    }
}
