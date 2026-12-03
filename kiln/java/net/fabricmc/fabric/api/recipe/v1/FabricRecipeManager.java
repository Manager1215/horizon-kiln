// Kiln's stand-in for a Fabric API interface the Fabric API injects into a game class (D-346): its names and
// signatures, with simple bodies where Kiln can give the behaviour.

package net.fabricmc.fabric.api.recipe.v1;

import java.util.Collection;
import java.util.stream.Stream;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

/** What the Fabric API adds to the game's RecipeManager: its recipes of a type, and those an input matches (the manager's own). */
public interface FabricRecipeManager extends FabricRecipeAccess {
    default <I extends RecipeInput, T extends Recipe<I>> Stream<RecipeHolder<T>> getAllMatches(RecipeType<T> type,
            I input, Level level) {
        return getAllOfType(type).stream().filter(holder -> holder.value().matches(input, level));
    }

    default <I extends RecipeInput, T extends Recipe<I>> Collection<RecipeHolder<T>> getAllOfType(RecipeType<T> type) {
        kiln.Missing.called("net.fabricmc.fabric.api.recipe.v1.FabricRecipeManager.getAllOfType");
        return java.util.List.of();
    }
}
