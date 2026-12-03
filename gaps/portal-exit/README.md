# portal-exit: which portal a Nether portal trip comes out of

**Status:** filled by this module on Horizon Nightly 2026-11-04 (3fb4c31): built and played against it (2026-11-27).

## What Horizon lacks

Game version 26.3, Horizon Nightly 2026-11-04 (3fb4c31).

Where a trip through a Nether portal comes out is vanilla's `NetherPortalBlock.getExitPortal`: the closest portal to
the scaled position (`PortalForcer.findClosestPortalPosition`), else a new one. Horizon ports it in Rust
(`Game::nether_exit_portal`, `nether_portal.rs`), from a `Plan` that names no traveller, and no native hook fires
there: `native_player_portal` can only cancel the trip, and `native_player_changed_dimension` is heard on a dedicated
server only, after the move. So a native mod can't send a player back out of the portal they came in by, nor learn
which portal block that was (vanilla's `Entity.portalProcess` entry, the `lastPos` mods read). Mods seen stopping
here: NetherPortalFix (`netherportalfix`), whose whole feature is exactly that.

## How the module fills it

One support module and three hooks, no change to Horizon's source:

- `gap_portal_exit.rs`, a child module of `horizon_client::game`: `listen_departure` registers a native mod's
  hearing of a player about to go through a Nether portal (`Departure`: the player, the dimension left and entered,
  the portal block entered); `listen_exit` registers an answer for where a trip comes out (`Exit`: the traveller, the
  dimension entered, Horizon's approximate exit, and the answer, a portal block or None).
- `gap_portal_plan_return.rs`, a RETURN hook on `portal_plan`: the entry portal and approximate exit of the plan just
  made. A player's plan is made right before their trip is asked for (`server_player_portal_allowed`).
- `gap_player_portal_head.rs`, a HEAD hook on `native_player_portal`: for a Nether portal's trip, the plan just made is
  the player's; the trip is remembered by its approximate exit and the mods hear of it.
- `gap_nether_exit_head.rs`, a cancellable HEAD hook on `nether_exit_portal`: the traveller is the one remembered for
  the plan's approximate exit (0 for a mob or an item); when a mod answers with a block that is still a Nether portal,
  the trip comes out of the portal around it (`largest_rectangle_around`, as Horizon's own), its chunk ticketed as
  Horizon's; otherwise Horizon searches as before.

## How to turn it on

Add the module's `horizon-mixin.toml` to a mod bundle built for 3fb4c31, and call
`crate::game::gap_portal_exit::listen_departure(...)` and/or `listen_exit(...)` from your own module (once is enough;
again does nothing). Without a listener the hooks cost a lock or two per portal trip.

## Its test

Two Overworld portals 24 blocks apart that lead to the same Nether portal: a listener that remembers the entry of
each player's trip and answers it on the way back brings the player out of the portal they went in by (Horizon alone
brings them out of the closer one). Played on 3fb4c31 with the window's own player: their trips go through
`server_player_portal_allowed` and `nether_exit_portal` as a guest's do, and the second return came out of the
second portal.

## What is still missing

- A trip that a later mod cancels at `native_player_portal` is remembered until the list is full (64 trips): its
  answer would go to the next trip with the same approximate exit, which is the same trip tried again.
- An End portal's trip has a fixed exit; it isn't asked.
- Horizon tells of the end of a move into another level (`native_player_changed_dimension`) for a guest only, not
  for the window's own player: a listener that needs it takes the player's first tick in the new level instead.
