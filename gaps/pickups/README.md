# pickups: what was just taken from the ground

**Status:** filled for Horizon Nightly 2026-11-04 (3fb4c31), written for Kiln (Pick Up Notifier). Not yet checked
against newer Nightlies.

## What Horizon lacks

Game version 26.3, Horizon Nightly 2026-11-04 (3fb4c31).

When a player or a mob takes an item, an experience orb, an arrow or a trident from the ground, the game's server
sends `ClientboundTakeItemEntityPacket`, and the client's `ClientPacketListener.handleTakeItemEntity` plays the pickup
sound, adds the `ItemPickupParticle` that flies the taken thing into the taker, and shrinks or removes it. A mod may
hook that method to learn what the player picked up, and then show it, count it, or anything else the mod decides.
Horizon does all of this in Rust (`horizon_client::game::pickups`, the same for its own world and a server's), and a
native mod hears of no pickup there. Mods seen stopping here: Pick Up Notifier (a notice of each item and experience
picked up, at the screen's corner).

## How the module fills it

`gap_pickups.rs`, a child module of `horizon_client::game` (`crate::game::gap_pickups`), keeps the pickups noted, up
to 64, the oldest dropped first. One hook, no change to Horizon's source:

- `gap_pickups_hook.rs`, HEAD of `Game::add_pickup_toward`, where every pickup Horizon shows starts its flight (its
  own world's items and orbs, a server's take packets, mobs' and piglins' pickups): the taken entity's id, what it was
  (an item's or a trident's stack, an orb's value, an arrow), who took it (the player, or a mob's id) and where it was.

A pickup Horizon shows no flight for (its taker unknown) is no pickup here either, as in the game, where
`handleTakeItemEntity` does nothing without the taken entity.

## How to turn it on

This folder is a native-mod bundle (`horizon-mixin.toml`): build it into the game with Horizon's native-mod tools
like any other (`native.py build`, from the horizon-mods repository). A native mod in `horizon_client::game` then calls
`gap_pickups::set_on(true)` and takes `take(n)` each tick.
[horizon-kiln](https://github.com/Manager1215/horizon-kiln) carries the same files in its own bundle and answers with
the Java mods' mixins into `ClientPacketListener.handleTakeItemEntity`; with Kiln in, don't add this one too (the hook
would run twice).

## Test

Unit tests inside `gap_pickups.rs`, run by `cargo test -p horizon-client gap_pickups` in the game's workspace with the
bundle applied: nothing while off; the pickups oldest first, each given once; the newest 64 kept; turning off forgets.

## Still missing

- **The taken amount.** When the taker has room for part of a stack only, the stack noted is the whole one, as it lay
  on the ground (Horizon's flight shows the whole stack too); the game's packet says the amount taken.
