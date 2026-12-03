// SPDX-License-Identifier: MIT
// horizon-gaps `takeover`: a game's screen that a mod swaps for a screen of its own as the game opens it (26.3's
// `Gui.setScreen`, where a mod's mixin returns its screen in place of vanilla's), which Horizon opens and draws in Rust
// with no say for a mod. A public child module of `horizon_client_render::ui`; std only, so a mod's own tests can
// include it. README.md says what Horizon lacks.
use std::collections::BTreeSet;
use std::sync::Mutex;

/// The game's screens this module's hooks ask about, by vanilla's screen: `key_binds` (`KeyBindsScreen`, Options >
/// Controls > Key Binds) and `advancements` (`AdvancementsScreen`, the advancements key and the pause menu's button).
pub const SCREENS: [&str; 2] = ["key_binds", "advancements"];

struct Takeover {
    /// The screens a mod takes: the game doesn't open them, the mod opens its own.
    taken: BTreeSet<String>,
    /// The screens the game was about to open and didn't, oldest first, for the mod to open its own.
    asked: Vec<String>,
}

static TAKEOVER: Mutex<Takeover> = Mutex::new(Takeover {
    taken: BTreeSet::new(),
    asked: Vec::new(),
});

fn state() -> std::sync::MutexGuard<'static, Takeover> {
    TAKEOVER.lock().unwrap_or_else(|e| e.into_inner())
}

/// The screens a mod takes from now on (the ones before are given back).
pub fn set_taken<I: IntoIterator<Item = S>, S: Into<String>>(names: I) {
    let mut s = state();
    let Takeover { taken, asked } = &mut *s;
    *taken = names.into_iter().map(Into::into).collect();
    asked.retain(|n| taken.contains(n));
}

/// Whether a mod takes screen `name`.
pub fn taken(name: &str) -> bool {
    state().taken.contains(name)
}

/// The game is about to open screen `name`: true when a mod takes it, so the game leaves it closed and the mod is
/// asked to open its own (`take_asked`); false for the game's own screen.
pub fn take(name: &str) -> bool {
    let mut s = state();
    if !s.taken.contains(name) {
        return false;
    }
    // The same screen asked twice before the mod answered (a key held, two clicks): once.
    if !s.asked.iter().any(|n| n == name) {
        s.asked.push(name.to_owned());
    }
    true
}

/// The screens the game left closed for a mod since the last call, oldest first.
pub fn take_asked() -> Vec<String> {
    std::mem::take(&mut state().asked)
}

#[cfg(test)]
mod tests {
    use super::*;

    // One test: the state is global, and tests run in parallel.
    #[test]
    fn a_taken_screen_is_left_closed_and_asked_once() {
        set_taken(Vec::<String>::new());
        assert!(!take("key_binds"));
        assert!(take_asked().is_empty());
        set_taken(["key_binds"]);
        assert!(taken("key_binds"));
        assert!(!taken("advancements"));
        assert!(take("key_binds"));
        assert!(take("key_binds"));
        assert!(!take("advancements"));
        assert_eq!(take_asked(), vec!["key_binds".to_owned()]);
        assert!(take_asked().is_empty());
        assert!(take("key_binds"));
        set_taken(["advancements"]);
        assert!(take_asked().is_empty());
        set_taken(Vec::<String>::new());
    }
}
