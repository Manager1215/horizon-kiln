// Cancellable HEAD of a crafting menu's `Menu::recompute` (`CraftingMenu.slotChangedCraftingGrid`, D-255): a grid
// Horizon's own recipes don't make may make a recipe of a Java mod's own type, asked of Kiln's Java
// (`crafting::kiln_custom_crafting`); its result fills the result slot. Every other grid is Horizon's own. (Not a hook
// on `Recipes::find_with`: a helper's answer may borrow from one argument only, and that one returns a borrowed id.)
fn kiln_custom_crafting_recompute(menu: &mut Menu, env: &Env<'_>) -> std::ops::ControlFlow<()> {
    if menu.grid_size == 0 {
        return std::ops::ControlFlow::Continue(());
    }
    match crate::crafting::kiln_custom_crafting::find(env.recipes, &menu.containers[GRID], menu.grid_size) {
        Some((_, made)) => {
            menu.containers[RESULT][0] = Some(made);
            std::ops::ControlFlow::Break(())
        }
        None => std::ops::ControlFlow::Continue(()),
    }
}
