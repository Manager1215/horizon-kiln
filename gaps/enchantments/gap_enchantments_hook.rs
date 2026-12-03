// SPDX-License-Identifier: MIT
// HEAD of `native_tick` (horizon-gaps, `enchantments`): once a world's tables are built (a world's first open, each
// `/reload`), their registry gets the enchantments of the mods' namespaces and of the world's data packs
// (gap_enchantments.rs), for its items and its stations, which share it. The functions that build the registry can't
// take a hook that changes their result (they return `Self`, or use `?`, closures or logging macros), so it is
// replaced here, before the tick runs anything; the registry it put in is kept to know the tables are done.
// The commands' `enchantment` argument checks its own id lists, which the game fills when a world opens
// (`build_registries`: the game's folder, then the exported `by_registry`, which the parser reads first): the
// registry's ids join both here too, again whenever they are built anew (their lengths then differ from the ones
// left here).
fn gap_enchantments(game: &mut crate::game::Game<'_>) {
    use horizon_items::enchant::{Enchantments, gap_enchantments};
    use std::sync::{Arc, Mutex};
    static DONE: Mutex<Option<(Arc<Enchantments>, [usize; 2])>> = Mutex::new(None);
    let root = game.options.resources.clone();
    let Some(tables) = game.world_tables.as_mut() else {
        return;
    };
    let Ok(mut done) = DONE.lock() else {
        return;
    };
    let reg = &mut game.ui.registries;
    if let Some((registry, seen)) = done.as_mut() {
        if Arc::ptr_eq(registry, &tables.items.enchantments) {
            let exported = reg.by_registry.get_mut("minecraft:enchantment");
            let lens = [
                reg.enchantments.len(),
                exported.as_ref().map_or(0, |r| r.ids.len()),
            ];
            if *seen != lens {
                gap_enchantments::command_ids(&mut reg.enchantments, registry);
                let mut exported_len = 0;
                if let Some(r) = exported {
                    gap_enchantments::command_ids(&mut r.ids, registry);
                    exported_len = r.ids.len();
                }
                *seen = [reg.enchantments.len(), exported_len];
            }
            return;
        }
    }
    let overlay = horizon_world::loot::PackOverlay {
        files: &tables.files,
    };
    if !gap_enchantments::files(&root, &overlay).is_empty() {
        let registry = Enchantments::load_with(&root, &overlay);
        let registry = Arc::new(gap_enchantments::add(registry, &root, &overlay));
        tables.items.enchantments = Arc::clone(&registry);
        tables.stations.enchantments = Arc::clone(&registry);
    }
    // The lists are merged on the next tick (no length was seen for this registry).
    *done = Some((Arc::clone(&tables.items.enchantments), [usize::MAX; 2]));
}
