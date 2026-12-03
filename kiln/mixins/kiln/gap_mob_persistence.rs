// SPDX-License-Identifier: MIT
// horizon-gaps `mob-persistence`: whether a mob that picked up an item stays persistent is a mod's to decide. A child
// module of `horizon_client::game` (Game's mobs are its own); README.md says what Horizon lacks.
use super::Game;
use std::collections::HashSet;
use std::sync::Mutex;

/// A native mod's answer for a mob that the looting loop just made persistent (it picked up an item and wears or
/// holds it, `Mob.equipItemIfPossible`): the game, the mob's dimension, id and kind, and `persistent`, Horizon's
/// answer (true) as the mods before it left it. Set it to false and the mob may despawn again, as before its pickup.
pub(super) type PickupPersistence = for<'a, 'b> fn(&'a mut Game<'b>, &str, u32, &str, &mut bool);

/// The answers native mods registered, in the order they did.
static LISTENERS: Mutex<Vec<PickupPersistence>> = Mutex::new(Vec::new());

/// The mobs that weren't persistent when this tick's looting loop began, by id.
static BEFORE: Mutex<Option<HashSet<u32>>> = Mutex::new(None);

/// Registers `answer` for every mob the looting loop makes persistent from now on; registering it again does nothing.
pub(super) fn listen(answer: PickupPersistence) {
    if let Ok(mut listeners) = LISTENERS.lock()
        && !listeners.iter().any(|f| *f as usize == answer as usize)
    {
        listeners.push(answer);
    }
}

/// Whether a native mod registered an answer.
fn heard() -> bool {
    LISTENERS.lock().is_ok_and(|l| !l.is_empty())
}

/// The head of the looting loop: which mobs aren't persistent yet. Nothing when no mod listens or nothing lies on the
/// ground (the loop then does nothing either).
pub(super) fn before(game: &Game<'_>) {
    let ids = (heard() && !game.dropped.is_empty())
        .then(|| game.mobs.iter().filter(|m| !m.persistent).map(|m| m.id).collect::<HashSet<u32>>());
    if let Ok(mut before) = BEFORE.lock() {
        *before = ids;
    }
}

/// The loop's end: each mob it made persistent, as the mods answer.
pub(super) fn after(game: &mut Game<'_>) {
    let Some(before) = BEFORE.lock().ok().and_then(|mut b| b.take()) else {
        return;
    };
    let gained: Vec<(u32, String)> = game
        .mobs
        .iter()
        .filter(|m| m.persistent && before.contains(&m.id))
        .map(|m| (m.id, m.kind.id.clone()))
        .collect();
    if gained.is_empty() {
        return;
    }
    let listeners: Vec<PickupPersistence> = LISTENERS.lock().map(|l| l.clone()).unwrap_or_default();
    let dimension = game.dim.id().to_owned();
    for (id, kind) in gained {
        let mut persistent = true;
        for answer in &listeners {
            answer(game, &dimension, id, &kind, &mut persistent);
        }
        if !persistent && let Some(m) = game.mobs.iter_mut().find(|m| m.id == id) {
            m.persistent = false;
        }
    }
}
