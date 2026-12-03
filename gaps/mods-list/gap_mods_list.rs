// SPDX-License-Identifier: MIT
// horizon-gaps `mods-list`: a list of trait mods that isn't empty, for a game whose mods are mixin bundles only. A child
// module of `horizon_client::game`; README.md says what Horizon lacks.
use crate::mod_api::Hooks;
use std::sync::OnceLock;

/// The one entry of the list when no trait mod is installed: it answers no hook (every `Hooks` method is a default).
struct Placeholder;

impl Hooks for Placeholder {}

static PLACEHOLDER: OnceLock<Box<[Box<dyn Hooks>]>> = OnceLock::new();

/// The list `mods()` found, or, when it is empty, a list of the placeholder alone. A list with a mod in it stays as it
/// is.
pub fn list(found: &'static [Box<dyn Hooks>]) -> &'static [Box<dyn Hooks>] {
    if !found.is_empty() {
        return found;
    }
    PLACEHOLDER.get_or_init(|| vec![Box::new(Placeholder) as Box<dyn Hooks>].into_boxed_slice())
}
