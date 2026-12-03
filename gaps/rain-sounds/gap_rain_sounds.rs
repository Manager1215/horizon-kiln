// SPDX-License-Identifier: MIT
// horizon-gaps `rain-sounds`: the rain's sound, which the game's `ClientLevel.tickWeatherEffects` plays at the last
// raining column near the camera, given to a native mod to play (or to play a sound of its own instead). A public
// child module of `horizon_client_render::audio`; README.md says what Horizon lacks.
use std::collections::VecDeque;
use std::sync::Mutex;
use std::sync::atomic::{AtomicBool, Ordering};

/// The most rain sounds kept between two takes, the oldest dropped first.
pub const KEPT: usize = 8;

/// The game's two rain sounds: in the open, and the quieter one from above when the player is under a roof.
pub const RAIN: &str = "minecraft:weather.rain";
pub const RAIN_ABOVE: &str = "minecraft:weather.rain.above";

/// A rain sound Horizon would have played.
#[derive(Clone, Debug, PartialEq)]
pub struct RainSound {
    /// [`RAIN`] or [`RAIN_ABOVE`].
    pub event: &'static str,
    /// The centre of the block where the rain falls.
    pub at: [f64; 3],
    pub volume: f32,
    pub pitch: f32,
}

static ON: AtomicBool = AtomicBool::new(false);
static NOTED: Mutex<VecDeque<RainSound>> = Mutex::new(VecDeque::new());

/// Turns the gap on (a native mod plays the rain's sounds: Horizon's own are left out) or off (Horizon plays them, and
/// what was noted is forgotten).
pub fn set_on(on: bool) {
    ON.store(on, Ordering::Relaxed);
    if !on && let Ok(mut noted) = NOTED.lock() {
        noted.clear();
    }
}

/// Whether the rain's sounds are a native mod's to play.
pub fn is_on() -> bool {
    ON.load(Ordering::Relaxed)
}

/// The hook: a sound Horizon is about to play for this client only. A rain sound while on is noted and taken (true:
/// Horizon doesn't play it); anything else is Horizon's.
pub fn taken(event: &str, at: Option<[f64; 3]>, volume: f32, pitch: f32) -> bool {
    if !is_on() {
        return false;
    }
    let event = match event {
        RAIN => RAIN,
        RAIN_ABOVE => RAIN_ABOVE,
        _ => return false,
    };
    let Some(at) = at else {
        return false;
    };
    if let Ok(mut noted) = NOTED.lock() {
        noted.push_back(RainSound { event, at, volume, pitch });
        while noted.len() > KEPT {
            noted.pop_front();
        }
    }
    true
}

/// Up to `n` of the rain sounds noted since the last take, oldest first; they are not given again.
pub fn take(n: usize) -> Vec<RainSound> {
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

    // One test: the noted sounds are one list for the whole process.
    #[test]
    fn takes_only_rain_sounds_only_while_on() {
        set_on(false);
        assert!(!taken(RAIN, Some([0.5, 64.5, 0.5]), 0.2, 1.0), "off: Horizon plays it");
        assert!(take(KEPT).is_empty());

        set_on(true);
        assert!(!taken("minecraft:entity.item.pickup", Some([0.0; 3]), 0.2, 1.0), "not a rain sound");
        assert!(!taken(RAIN, None, 0.2, 1.0), "a rain sound with no place isn't the weather's");
        assert!(taken(RAIN, Some([0.5, 64.5, 0.5]), 0.2, 1.0));
        assert!(taken(RAIN_ABOVE, Some([1.5, 70.5, 0.5]), 0.1, 0.5));
        assert_eq!(
            take(KEPT),
            vec![
                RainSound { event: RAIN, at: [0.5, 64.5, 0.5], volume: 0.2, pitch: 1.0 },
                RainSound { event: RAIN_ABOVE, at: [1.5, 70.5, 0.5], volume: 0.1, pitch: 0.5 },
            ]
        );
        assert!(take(KEPT).is_empty(), "a sound is given once");

        for i in 0..KEPT + 3 {
            taken(RAIN, Some([i as f64, 0.0, 0.0]), 0.2, 1.0);
        }
        let kept = take(usize::MAX);
        assert_eq!(kept.len(), KEPT);
        assert_eq!(kept[0].at[0], 3.0, "the oldest are dropped first");

        taken(RAIN, Some([0.0; 3]), 0.2, 1.0);
        set_on(false);
        assert!(take(KEPT).is_empty(), "turning off forgets");
    }
}
