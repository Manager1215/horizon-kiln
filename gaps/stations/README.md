# stations: smithing without a template, a stonecutting result's components

**Status:** filled by this module on Horizon Nightly 2026-11-04 (3fb4c31). Not yet checked against newer Nightlies.

## What Horizon lacks

Game version 26.3, Horizon Nightly 2026-11-04 (3fb4c31).

- **Smithing without a template or addition.** In 26.3 a `minecraft:smithing_transform` recipe's `template` and
  `addition` are both optional: a recipe that leaves one out matches with that slot empty. Horizon reads a missing
  key as an ingredient that nothing matches, and its smithing table asks for all three slots, so such a recipe never
  smiths. Mods seen stopping here: Old Netherite Crafts (a diamond tool and a netherite ingot, no template).
- **A stonecutting result's components.** A recipe's `result` is an item stack template: id, count and
  `components`. Horizon's stonecutter keeps only the id and the count, so a result that names components loses them.
  Mods seen stopping here: Painting Cutter (each painting variant, `minecraft:painting/variant`, cut from a painting).

## How the module fills it

Two hooks and one support module, no change to Horizon's source:

- `gap_stations.rs`, a public child module of `horizon_client::stations`: `fill` reads each stonecutting recipe's
  file (a world's packs' top file for its id, else the resources') and puts its `result.components` on the result,
  and notes which smithing transform recipes leave out the template or the addition; `smithing` answers a smithing
  table whose template or addition slot is empty with such a recipe, matched as Horizon matches the others.
- `gap_stations_hook.rs`, a HEAD hook on `native_tick`: `fill` runs once per world's tables (their first build, each
  `/reload`). The functions that build the tables can't take a hook that changes their result on this Nightly's
  mixin tool (they return `Self` or use `?`), hence the tick.
- `gap_smithing_hook.rs`, a cancellable HEAD hook on `StationRecipes::smithing_result` (the smithing table's
  result): with the template or the addition slot empty, `smithing`'s answer; every other case is Horizon's own.
  (`smithing_recipe` returns an id borrowed from the tables, which a hook's helper can't answer with on this tool;
  so taking such a result awards no recipe.)

## How to turn it on

Add the module's `horizon-mixin.toml` to a mod bundle built for 3fb4c31. On a Nightly that reads optional smithing
ingredients and keeps a stonecutting result's components, switch it off: the hooks would only repeat Horizon's work.
