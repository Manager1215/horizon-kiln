// SPDX-License-Identifier: MIT
// horizon-gaps `drips`: where a falling drip landed (`DripParticle.FallAndLandParticle.postMoveUpdate`), for a
// native mod to answer, as the game's drips do for mixins into that method (a sound where water or lava lands).
//
// A child of `horizon_client_render::particles` (`horizon_client::particles::gap_drips`). Two HEAD hooks: one on
// `ParticleEngine::tick_particle` notes the falling-and-landing drip being ticked; one on `ParticleEngine::add` takes
// the drip's landing particle (its `next`, added where it landed, unmoving) as its landing. Nothing is noted while
// the module is off ([`set_on`]): then each hook costs one atomic load.

use super::{Behaviour, DripStage, Fluid, Particle, ParticleOptions, ParticleType};
use std::cell::Cell;
use std::collections::VecDeque;
use std::sync::Mutex;
use std::sync::atomic::{AtomicBool, Ordering};

/// The drip's fluid ([`Landed::fluid`]): none (honey, an obsidian tear), water, lava.
pub const NONE: u8 = 0;
pub const WATER: u8 = 1;
pub const LAVA: u8 = 2;

/// Landings kept for [`take_landed`] at most; past them the oldest go.
pub const KEPT: usize = 256;

/// How far (blocks, each axis) a drip may move in the tick it lands: its fall at the most (gravity 0.06, drag 0.98)
/// is under 3 a tick.
const REACH: f64 = 4.0;

/// One drip that landed.
#[derive(Clone, Copy, Debug, PartialEq)]
pub struct Landed {
    /// [`NONE`], [`WATER`] or [`LAVA`].
    pub fluid: u8,
    /// Where it landed (the particle's position, its feet).
    pub at: [f64; 3],
    /// Horizon played a sound for it itself (dripstone's drips, honey's): the game's own subclasses of these
    /// override `postMoveUpdate`, so a mixin into `FallAndLandParticle`'s isn't run for them.
    pub sounded: bool,
}

static ON: AtomicBool = AtomicBool::new(false);
static LANDED: Mutex<VecDeque<Landed>> = Mutex::new(VecDeque::new());

/// The drip being ticked on this thread: its fluid, its landing particle, whether Horizon sounds it, and where it
/// was before the tick.
#[derive(Clone, Copy)]
struct Falling {
    fluid: u8,
    next: ParticleType,
    sounded: bool,
    from: [f64; 3],
}

thread_local! {
    static TICKING: Cell<Option<Falling>> = const { Cell::new(None) };
}

/// Turns noting on or off; off forgets what was noted.
pub fn set_on(on: bool) {
    ON.store(on, Ordering::Relaxed);
    TICKING.with(|t| t.set(None));
    if !on {
        LANDED.lock().unwrap_or_else(|e| e.into_inner()).clear();
    }
}

pub fn is_on() -> bool {
    ON.load(Ordering::Relaxed)
}

/// The landings noted since the last call, oldest first, `n` at most (the rest wait).
pub fn take_landed(n: usize) -> Vec<Landed> {
    let mut landed = LANDED.lock().unwrap_or_else(|e| e.into_inner());
    let n = n.min(landed.len());
    landed.drain(..n).collect()
}

/// HEAD of `tick_particle`: the particle about to tick, noted if it is a drip that falls and lands.
pub fn ticking(p: &Particle) {
    if !ON.load(Ordering::Relaxed) {
        return;
    }
    let falling = match p.behaviour {
        Behaviour::Drip {
            fluid,
            stage: DripStage::FallAndLand,
            next: Some(next),
            sound,
        } if !p.removed => Some(Falling {
            fluid: match fluid {
                Fluid::Water => WATER,
                Fluid::Lava => LAVA,
                Fluid::None => NONE,
            },
            next,
            sounded: sound.is_some(),
            from: p.position,
        }),
        _ => None,
    };
    TICKING.with(|t| t.set(falling));
}

/// HEAD of `add`: a particle added. The landing particle of the drip being ticked, unmoving and near it, is its
/// landing (`postMoveUpdate` with `onGround`); taken once.
pub fn added(options: &ParticleOptions, at: [f64; 3], v: [f64; 3]) {
    if !ON.load(Ordering::Relaxed) {
        return;
    }
    let Some(falling) = TICKING.with(Cell::get) else {
        return;
    };
    let near = (0..3).all(|i| (at[i] - falling.from[i]).abs() <= REACH);
    if options.ty != falling.next || v != [0.0; 3] || !near {
        return;
    }
    TICKING.with(|t| t.set(None));
    let mut landed = LANDED.lock().unwrap_or_else(|e| e.into_inner());
    if landed.len() >= KEPT {
        landed.pop_front();
    }
    landed.push_back(Landed {
        fluid: falling.fluid,
        at,
        sounded: falling.sounded,
    });
}

#[cfg(test)]
mod tests {
    use super::*;

    fn drip(fluid: Fluid, next: ParticleType, sound: Option<&'static str>, at: [f64; 3]) -> Particle {
        let mut p = Particle::blank(ParticleType::FallingWater, at);
        p.behaviour = Behaviour::Drip {
            fluid,
            stage: DripStage::FallAndLand,
            next: Some(next),
            sound,
        };
        p
    }

    // One test: the module's state is the process's.
    #[test]
    fn gap_drips_notes_a_falling_drips_landing_once_while_on() {
        let splash = ParticleOptions::simple(ParticleType::Splash);
        let water = drip(Fluid::Water, ParticleType::Splash, None, [1.5, 70.0, 2.5]);
        // Off: nothing.
        set_on(false);
        ticking(&water);
        added(&splash, [1.5, 69.0, 2.5], [0.0; 3]);
        assert!(take_landed(8).is_empty());
        // On: the drip's splash where it landed is its landing, once.
        set_on(true);
        ticking(&water);
        added(&splash, [1.5, 69.0, 2.5], [0.0; 3]);
        added(&splash, [1.5, 69.0, 2.5], [0.0; 3]);
        assert_eq!(
            take_landed(8),
            [Landed { fluid: WATER, at: [1.5, 69.0, 2.5], sounded: false }]
        );
        // Not a landing: another type, a moving particle, far away, after another particle's tick.
        ticking(&water);
        added(&ParticleOptions::simple(ParticleType::Smoke), [1.5, 69.0, 2.5], [0.0; 3]);
        added(&splash, [1.5, 69.0, 2.5], [0.0, 0.1, 0.0]);
        added(&splash, [20.0, 69.0, 2.5], [0.0; 3]);
        ticking(&Particle::blank(ParticleType::Smoke, [1.5, 69.0, 2.5]));
        added(&splash, [1.5, 69.0, 2.5], [0.0; 3]);
        assert!(take_landed(8).is_empty());
        // Dripstone's lava drip: Horizon sounds it itself.
        let lava = drip(
            Fluid::Lava,
            ParticleType::LandingLava,
            Some("minecraft:block.pointed_dripstone.drip_lava"),
            [0.5, 10.0, 0.5],
        );
        ticking(&lava);
        added(&ParticleOptions::simple(ParticleType::LandingLava), [0.5, 9.0, 0.5], [0.0; 3]);
        assert_eq!(
            take_landed(8),
            [Landed { fluid: LAVA, at: [0.5, 9.0, 0.5], sounded: true }]
        );
        // Kept to KEPT, the newest; taken n at a time.
        for i in 0..u16::try_from(KEPT).unwrap() + 2 {
            ticking(&water);
            added(&splash, [1.5, 70.0 - f64::from(i) / 1000.0, 2.5], [0.0; 3]);
        }
        let first = take_landed(1);
        assert_eq!(first[0].at[1], 70.0 - 2.0 / 1000.0);
        assert_eq!(take_landed(KEPT * 2).len(), KEPT - 1);
        set_on(false);
    }
}
