// SPDX-License-Identifier: MIT
// Cancellable HEAD of `StationRecipes::smithing_result` (horizon-gaps, `stations`; `SmithingMenu.createResult`): with
// the template or addition slot empty, a transform recipe that leaves that ingredient out answers (gap_stations.rs);
// every other case is Horizon's own. (Not a hook on `smithing_recipe`: a helper's answer may borrow from one argument
// only, and that one returns a borrowed id; the take awards no recipe for such a smithing.)
fn gap_smithing_result(
    recipes: &StationRecipes,
    template: Option<&ItemStack>,
    base: Option<&ItemStack>,
    addition: Option<&ItemStack>,
) -> std::ops::ControlFlow<Option<ItemStack>> {
    match self::gap_stations::smithing(recipes, template, base, addition) {
        Some((_, made)) => std::ops::ControlFlow::Break(Some(made)),
        None => std::ops::ControlFlow::Continue(()),
    }
}
