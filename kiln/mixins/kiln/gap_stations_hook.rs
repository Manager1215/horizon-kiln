// SPDX-License-Identifier: MIT
// HEAD of `native_tick` (horizon-gaps, `stations`): once a world's tables are built (a world's first open, each
// `/reload`), its station recipes get what Horizon's load leaves out (gap_stations.rs): the components of each
// stonecutting result, and which smithing recipes have no template or addition. The load returns `Self` and uses
// closures and `?`, which this Nightly's mixin tool can't hook for its result, so the built tables are completed
// here, before the tick runs anything; the recipes' places mark the tables as done.
fn gap_stations(game: &mut crate::game::Game<'_>) {
    use std::sync::Mutex;
    static DONE: Mutex<Option<(usize, usize, usize)>> = Mutex::new(None);
    let root = game.options.resources.clone();
    let Some(tables) = game.world_tables.as_mut() else {
        return;
    };
    let recipes = &mut tables.stations.recipes;
    let mark = (
        recipes.stonecutting.as_ptr() as usize,
        recipes.smithing.as_ptr() as usize,
        recipes.stonecutting.len() + recipes.smithing.len(),
    );
    let Ok(mut done) = DONE.lock() else {
        return;
    };
    if *done == Some(mark) {
        return;
    }
    let overlay = horizon_world::loot::PackOverlay {
        files: &tables.files,
    };
    horizon_client::stations::gap_stations::fill(recipes, &root, &overlay);
    *done = Some(mark);
}
