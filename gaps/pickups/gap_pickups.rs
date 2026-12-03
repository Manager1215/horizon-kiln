// SPDX-License-Identifier: MIT
// horizon-gaps `pickups`: what was just taken from the ground (an item, an experience orb, an arrow or a trident) and
// by whom, for a native mod to hear, as the game's client hears it in `ClientPacketListener.handleTakeItemEntity`. A
// child module of `horizon_client::game` (the pickups are Game's own); README.md says what Horizon lacks.
use crate::items::ItemStack;
use std::collections::VecDeque;
use std::sync::Mutex;
use std::sync::atomic::{AtomicBool, Ordering};

/// The most pickups kept between two takes, the oldest dropped first.
pub(super) const KEPT: usize = 64;

/// What was taken.
#[derive(Clone, Debug, PartialEq)]
pub(super) enum What {
    /// An item on the ground: its stack as it lay there (all of it, also when the taker had room for part only).
    Item(ItemStack),
    /// An experience orb: its value.
    Orb(u32),
    /// An arrow stuck in the ground.
    Arrow,
    /// A thrown trident: its stack.
    Trident(ItemStack),
}

/// One pickup.
#[derive(Clone, Debug, PartialEq)]
pub(super) struct Taken {
    /// The taken entity's id (0 for one a server never tracked).
    pub entity: u32,
    pub what: What,
    /// Who took it: `None` the player, else the id of the mob (or of another player on a server).
    pub collector: Option<u32>,
    /// Where it was when taken.
    pub at: [f64; 3],
}

static ON: AtomicBool = AtomicBool::new(false);
static NOTED: Mutex<VecDeque<Taken>> = Mutex::new(VecDeque::new());

/// Turns the noting on (a native mod listens) or off (and forgets what was noted).
pub(super) fn set_on(on: bool) {
    ON.store(on, Ordering::Relaxed);
    if !on && let Ok(mut noted) = NOTED.lock() {
        noted.clear();
    }
}

/// Whether pickups are noted.
pub(super) fn is_on() -> bool {
    ON.load(Ordering::Relaxed)
}

/// The hook: a pickup, as Horizon starts its flight into the taker (`ItemPickupParticle`). Nothing while off.
pub(super) fn note(taken: Taken) {
    if !is_on() {
        return;
    }
    if let Ok(mut noted) = NOTED.lock() {
        noted.push_back(taken);
        while noted.len() > KEPT {
            noted.pop_front();
        }
    }
}

/// Up to `n` of the pickups noted since the last take, oldest first; they are not given again.
pub(super) fn take(n: usize) -> Vec<Taken> {
    NOTED
        .lock()
        .map(|mut noted| {
            let n = n.min(noted.len());
            noted.drain(..n).collect()
        })
        .unwrap_or_default()
}

#[cfg(test)]
mod tests {
    use super::*;

    fn orb(entity: u32, collector: Option<u32>) -> Taken {
        Taken { entity, what: What::Orb(7), collector, at: [0.5, 64.0, 0.5] }
    }

    // One test: the noted pickups are one list for the whole process.
    #[test]
    fn notes_pickups_only_while_on_oldest_first_and_once() {
        set_on(false);
        note(orb(1, None));
        assert!(take(KEPT).is_empty(), "nothing is noted while off");

        set_on(true);
        note(orb(2, None));
        note(orb(3, Some(40)));
        assert_eq!(take(1), vec![orb(2, None)]);
        assert_eq!(take(KEPT), vec![orb(3, Some(40))]);
        assert!(take(KEPT).is_empty(), "a pickup is given once");

        for i in 0..(KEPT as u32 + 5) {
            note(orb(i, None));
        }
        let kept = take(usize::MAX);
        assert_eq!(kept.len(), KEPT);
        assert_eq!(kept[0].entity, 5, "the oldest are dropped first");

        note(orb(9, None));
        set_on(false);
        assert!(take(KEPT).is_empty(), "turning off forgets");
    }
}
