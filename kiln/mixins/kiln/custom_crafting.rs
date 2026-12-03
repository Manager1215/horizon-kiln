// A crafting grid's recipe of a Java mod's own type (D-255): `RecipeManager.getRecipeFor(CRAFTING, ...)` asks every
// crafting recipe, a mod's own kind among them (Sherd Duplication's `sherdduplication:copy_sherds`, matched by its
// code), while Horizon's grid matches only the game's kinds and leaves a mod's in `Recipes::custom`. A public child
// module of `horizon_client::crafting`; the hook at the head of a crafting menu's `Menu::recompute`
// (custom_crafting_hook.rs) asks here, and Kiln's server side answers through `ASK`, set by the integrated server's
// game (horizon.rs), which this crate can't reach itself.
use super::Recipes;
use crate::items::ItemStack;
use std::cell::RefCell;
use std::sync::OnceLock;

/// Kiln's server call for a grid (`size` by `size`, row by row) and the recipe types of Horizon's custom recipes:
/// the id of the mod's recipe that matches and what it makes. Set once Kiln's server side runs; on a thread whose
/// game has no Java server (the window's), it answers none at once.
pub type Ask = fn(kinds: &[&str], grid: &[Option<ItemStack>], size: usize) -> Option<(String, ItemStack)>;

pub static ASK: OnceLock<Ask> = OnceLock::new();

thread_local! {
    /// The last grid asked and its answer: a click and the take after it look the same grid up three times.
    static LAST: RefCell<Option<(Vec<Option<ItemStack>>, Option<(String, ItemStack)>)>> = const { RefCell::new(None) };
}

/// A grid only a recipe of a mod's own kind makes: Horizon's own recipes match it first (the game's kinds, in its
/// order, without the filled maps' scales: a map extended asks Java too, which makes nothing of it); only when they
/// find none, and Horizon has recipes of a mod's own kind, Kiln's Java: a recipe it names that Horizon has
/// (`Recipes::custom`) answers with its id and what it makes. None: Horizon's own answer stands.
pub fn find<'a>(
    recipes: &'a Recipes,
    grid: &[Option<ItemStack>],
    size: usize,
) -> Option<(&'a str, ItemStack)> {
    if recipes.custom.is_empty() || grid.iter().all(Option::is_none) {
        return None;
    }
    let ask = ASK.get()?;
    if recipes.find(grid, size).is_some() {
        return None;
    }
    let cached = LAST.with(|last| {
        last.borrow()
            .as_ref()
            .filter(|(seen, _)| seen.as_slice() == grid)
            .map(|(_, answer)| answer.clone())
    });
    let answer = match cached {
        Some(answer) => answer,
        None => {
            let kinds: Vec<&str> = recipes.custom.keys().map(String::as_str).collect();
            let answer = ask(&kinds, grid, size);
            LAST.with(|last| *last.borrow_mut() = Some((grid.to_vec(), answer.clone())));
            answer
        }
    };
    let (id, made) = answer?;
    let known = recipes.custom.values().flatten().find(|r| r.id == id)?;
    Some((known.id.as_str(), made))
}

/// A world opened or its packs reloaded: the grid seen last may match differently.
pub fn forget() {
    LAST.with(|last| *last.borrow_mut() = None);
}
