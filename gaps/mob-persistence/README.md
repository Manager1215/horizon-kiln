# mob-persistence: whether a mob that picked up an item stays persistent

**Status:** written for Horizon Nightly 2026-11-04 (3fb4c31); not yet built or played against it.

## What Horizon lacks

Game version 26.3, Horizon Nightly 2026-11-04 (3fb4c31).

A mob that picks up an item and wears or holds it (`Mob.equipItemIfPossible`, in `Mob.aiStep`'s looting) becomes
persistent: it no longer despawns when no player is near. Horizon ports this in its looting loop
(`Game::tick_mob_looting` and `equip_item_if_possible`, `mob_looting.rs`) and writes the mob's `persistent` flag
directly; it has no `setPersistenceRequired` a mod could hook, and no native hook fires for a mob's pickup
(`native_living_equipment_change` only listens, after the tick). So a native mod can't decide that such a mob may
still despawn. Mods seen stopping here: Let Me Despawn (`lmd`), whose main feature is exactly that.

## How the module fills it

One support module and two hooks, no change to Horizon's source:

- `gap_mob_persistence.rs`, a child module of `horizon_client::game`: `listen` registers a native mod's answer
  (`PickupPersistence`: the game, the mob's dimension, id and kind, and `persistent`, true as Horizon left it). `before`
  notes which mobs aren't persistent when the loop begins; `after` asks the answers, in the order they were
  registered, for each mob the loop made persistent, and clears the flag when they say so.
- `gap_mob_looting_head.rs`, a HEAD hook on `tick_mob_looting`: `before`. Nothing is noted when no mod listens or
  nothing lies on the ground (the loop does nothing then either).
- `gap_mob_looting_return.rs`, a RETURN hook on `tick_mob_looting`: `after`.

The despawn itself stays Horizon's (`check_despawn`): a mob whose flag was cleared despawns as any other.

## How to turn it on

Add the module's `horizon-mixin.toml` to a mod bundle built for 3fb4c31, and call
`crate::game::gap_mob_persistence::listen(your_answer)` from your own module (once is enough; again does nothing).
Without a listener the hooks cost one lock per tick.

## Its test

Not yet run: the module needs a build of the game with it. The check is a zombie next to a dropped iron helmet: it
wears the helmet, and with a listener that answers false, `data get entity <zombie> PersistenceRequired` reads `0b`
(`1b` without the module).

## What is still missing

- The mob's spawn reason (a spawner, a trial spawner): Horizon's `Mob` keeps none, so a mod can't tell spawner mobs
  apart later; `add_planned` (`spawner.rs`) has a closure, so its result can't take a RETURN hook on this Nightly.
- The despawn's other half: a mod can't keep a mob from despawning, or drop what it picked up as it despawns.
  `check_despawn` is a free function of `horizon_client_lib::mobs::ai` with no game at hand; a HEAD hook there could
  only answer from the mob's id.
- Other pickups that set the flag (a dispenser's equipment, `dispense_equipment`) aren't covered.
