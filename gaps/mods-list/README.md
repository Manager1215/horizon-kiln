# mods-list: a list of trait mods that isn't empty

**Status:** written for Horizon Nightly 2026-11-04 (3fb4c31).

## What Horizon lacks

Game version 26.3, Horizon Nightly 2026-11-04 (3fb4c31).

`mod_api::mods()` is the list of trait mods (bundles with an `[api]` crate), installed once by `entry::main_with`. A
mod written as a `horizon-mixin.toml` and helpers only has no such crate, so a game with mixin bundles alone has an empty
list. Thirty-one places of the game ask `mods().is_empty()` before they tell anyone: among them `native_joins_flush`
(`native_entity_join_level` never fires, so a mob joining the level is not heard) and the death of a player
(`guest_die`: `native_living_death`). A mixin bundle's hooks on these are never reached. Mods seen stopping here:
EaseonSS BatBeGone (a bat's join), Villager Names (the villager's join, to name it), Hardcore Revival (a player's death
to keep them alive).

## How the module fills it

`gap_mods_list.rs` (a child module of `horizon_client::game`, public) has a placeholder that implements `Hooks` with every
default, so it answers nothing; `gap_mods_list_return.rs`, a RETURN hook on `mod_api::mods`, gives a list of it alone
when the list the game found is empty. A game with a trait mod in it keeps its list.

## How to turn it on

Add the module's `horizon-mixin.toml` to a mod bundle built for 3fb4c31. Nothing to call.

## Its test

A mixin bundle with a hook on `native_entity_join_level` hears a `/summon`ed villager (it was told of none before).

## What is still missing

Every other check of `mods().is_empty()` opens too, and runs the hook's dispatch with a list of one placeholder that
answers nothing: a build that never had a trait mod now walks its hooks' dispatch, which costs little each.
