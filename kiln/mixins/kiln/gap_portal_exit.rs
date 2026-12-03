// SPDX-License-Identifier: MIT
// horizon-gaps `portal-exit`: which portal a player's trip through a Nether portal comes out of is a mod's to decide,
// and a mod hears where the player went in. A child module of `horizon_client::game` (Game's portals are its own);
// README.md says what Horizon lacks.
use super::Game;
use super::nether_portal::Plan;
use horizon_core::geometry::Axis;
use horizon_core::position::BlockPos;
use horizon_world::level::portal_travel::{FoundRectangle, largest_rectangle_around};
use std::sync::Mutex;

/// A native mod's hearing of a player about to go through a Nether portal: the game, the player's uuid, the dimension
/// left and the one entered, and the portal block they went in by (vanilla's `Entity.portalProcess` entry, the
/// `lastPos` mods read).
pub(super) type Departure = for<'a, 'b> fn(&'a mut Game<'b>, u128, &str, &str, [i32; 3]);

/// A native mod's answer for where a trip through a Nether portal comes out: the game, the traveller's uuid (0 for an
/// entity other than a player), the dimension entered, Horizon's approximate exit (the scaled position that
/// `PortalForcer.findClosestPortalPosition` searches around), and `exit`, the answer as the mods before it left it:
/// a portal block of the dimension entered to come out at, or None for Horizon's own search.
pub(super) type Exit = for<'a, 'b> fn(&'a mut Game<'b>, u128, &str, [i32; 3], &mut Option<[i32; 3]>);

static DEPARTURES: Mutex<Vec<Departure>> = Mutex::new(Vec::new());
static EXITS: Mutex<Vec<Exit>> = Mutex::new(Vec::new());

/// The last Nether portal plan Horizon made (`portal_plan`): the dimension left, the portal block entered, the
/// dimension entered and the approximate exit. A player's plan is made right before their trip is asked for.
static PLANNED: Mutex<Option<(&'static str, [i32; 3], &'static str, [i32; 3])>> = Mutex::new(None);

/// The players on their way through a Nether portal: the dimension entered, the approximate exit, the player.
static TRAVELLING: Mutex<Vec<(&'static str, [i32; 3], u128)>> = Mutex::new(Vec::new());

/// At most this many trips are remembered (a trip that never arrives, canceled by another mod, is dropped first).
const TRAVELLING_MAX: usize = 64;

/// Registers `hear` for every player about to go through a Nether portal; registering it again does nothing.
#[allow(dead_code)] // A bundle may carry the module and not listen yet (Kiln's, D-296).
pub(super) fn listen_departure(hear: Departure) {
    if let Ok(mut all) = DEPARTURES.lock()
        && !all.iter().any(|f| *f as usize == hear as usize)
    {
        all.push(hear);
    }
}

/// Registers `answer` for every trip through a Nether portal from now on; registering it again does nothing.
#[allow(dead_code)] // As listen_departure.
pub(super) fn listen_exit(answer: Exit) {
    if let Ok(mut all) = EXITS.lock()
        && !all.iter().any(|f| *f as usize == answer as usize)
    {
        all.push(answer);
    }
}

/// Whether a native mod listens at all.
fn heard() -> bool {
    DEPARTURES.lock().is_ok_and(|l| !l.is_empty()) || EXITS.lock().is_ok_and(|l| !l.is_empty())
}

/// The return of `portal_plan`: the plan of a trip through the Nether portal block `entry`, noted for the player's
/// trip that may follow.
pub(super) fn planned(game: &Game<'_>, entry: BlockPos, plan: &Plan) {
    if plan.end || !heard() {
        return;
    }
    let a = plan.approximate;
    if let Ok(mut planned) = PLANNED.lock() {
        *planned = Some((game.dim.id(), [entry.x, entry.y, entry.z], plan.dim.id(), [a.x, a.y, a.z]));
    }
}

/// The head of `native_player_portal`: player `player` is about to go from `from` to `to` by `cause`. For a Nether
/// portal's trip, the plan just made is theirs: the trip is remembered for its exit, and the mods hear of it.
pub(super) fn departing(game: &mut Game<'_>, player: u128, from: &str, to: &str, cause: &str) {
    if cause != "nether_portal" {
        return;
    }
    let Some((left, entry, entered, approximate)) = PLANNED.lock().ok().and_then(|mut p| p.take()) else {
        return;
    };
    if left != from || entered != to {
        return;
    }
    if let Ok(mut travelling) = TRAVELLING.lock() {
        travelling.retain(|(_, _, p)| *p != player);
        if travelling.len() >= TRAVELLING_MAX {
            travelling.remove(0);
        }
        travelling.push((entered, approximate, player));
    }
    let hear: Vec<Departure> = DEPARTURES.lock().map(|l| l.clone()).unwrap_or_default();
    for f in hear {
        f(game, player, from, to, entry);
    }
}

/// The head of `nether_exit_portal`: the exit the mods answer for `plan`'s trip, as the portal around the block they
/// name (Horizon's `largest_rectangle_around`, as for the one it finds), its chunk ticketed as Horizon's; None (Horizon
/// searches as before) when no mod answers, or the block they name is no Nether portal.
pub(super) fn exit(game: &mut Game<'_>, plan: &Plan) -> Option<FoundRectangle> {
    let answers: Vec<Exit> = EXITS.lock().map(|l| l.clone()).unwrap_or_default();
    if answers.is_empty() || plan.end {
        return None;
    }
    let entered = plan.dim.id();
    let a = plan.approximate;
    let approximate = [a.x, a.y, a.z];
    let traveller = TRAVELLING
        .lock()
        .ok()
        .and_then(|mut t| {
            let i = t.iter().position(|(d, at, _)| *d == entered && *at == approximate)?;
            Some(t.remove(i).2)
        })
        .unwrap_or(0);
    let mut exit = None;
    for answer in answers {
        answer(game, traveller, entered, approximate, &mut exit);
    }
    let [x, y, z] = exit?;
    let state = game.world.block(x, y, z);
    let x_axis = game.res.behaviours().portal_axis(state)?;
    game.place_portal_ticket((x >> 4, z >> 4));
    Some(largest_rectangle_around(
        BlockPos::new(x, y, z),
        if x_axis { Axis::X } else { Axis::Z },
        21,
        Axis::Y,
        21,
        |p| game.world.block(p.x, p.y, p.z) == state,
    ))
}
