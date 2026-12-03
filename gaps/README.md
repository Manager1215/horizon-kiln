# horizon-gaps

Parts of Minecraft: Java Edition 26.3 that [Horizon](https://github.com/horizon-rust/horizon) doesn't do yet, filled
from outside Horizon as native-mod mixins, under the MIT license (`LICENSE`). They are for Horizon's developers and other mod authors to read, take and reuse; a player does not install them (Kiln
already carries them), and each is written for the Nightly its note names, not for a newer one. Nothing here changes Horizon's source or asks anything of its maintainers.

They are written for [horizon-kiln](https://github.com/Manager1215/horizon-kiln), which runs Java (Fabric) mods in
Horizon, wherever a mod stops at something Horizon itself lacks. Each module is meant to be useful without Kiln.

## Layout

One folder per gap. Its `README.md` is the module's note:

- **What Horizon lacks**, by behaviour, with the game version and the Horizon Nightly it was seen on;
- **how the module fills it**;
- **how to turn it on**;
- **its test**;
- **what is still missing**.

Every source file starts with an MIT header (`SPDX-License-Identifier: MIT`). No Horizon, Minecraft or Mojang files
are copied here. When Horizon does a gap itself, the module is switched off for that Nightly and its note says since
which commit.

## Modules

| Module | Gap | Status |
|---|---|---|
| [`dimensions`](dimensions/README.md) | A data pack's or a mod's dimensions don't open as levels | Horizon's own since d083cc60 (2026-11-07); flat generators in those levels still missing |
| [`enchantments`](enchantments/README.md) | A mod's own namespace's and a world's data packs' enchantments aren't in the registry | Filled here for 3fb4c31; Horizon's own since 4aeb14b3 and b7078824 (2026-11-07, 2026-11-14) |
| [`stations`](stations/README.md) | A smithing recipe without a template or addition never smiths; a stonecutting result loses its components | Filled here for 3fb4c31 |
| [`worldgen`](worldgen/README.md) | A structure of a mod's own type, placement or pool element never generates; one processor of a mod's code stops its whole structure | Filled here for 3fb4c31 (start rules carried, layout rules and the processors themselves not) |
| [`chat`](chat/README.md) | A mod's chat caps, indicator bar, new-line intro and changed messages don't reach Horizon's chat | Filled here for 3fb4c31 |
| [`questions`](questions/README.md) | An experimental world's or data packs' question and a pack for another version's confirm can't be answered by a native mod | Filled here for 3fb4c31 |
| [`packs`](packs/README.md) | A native mod can't add data packs from outside a world's folder to every world | Filled here for 3fb4c31 |
| [`status`](status/README.md) | A native mod can't add a field to its LAN world's status or compare one in the server list | Filled here for 3fb4c31 |
| [`mods-list`](mods-list/README.md) | A game whose mods are mixin bundles only has an empty list of trait mods, so a mob's join and a player's death are never told to a hook | Written for 3fb4c31 |
| [`mob-persistence`](mob-persistence/README.md) | A mob that picked up an item turns persistent with no say for a mod | Written for 3fb4c31, not yet built |
| [`portal-exit`](portal-exit/README.md) | A trip through a Nether portal comes out where Horizon finds, with no say for a mod, and no mod hears which portal a player went in by | Written for 3fb4c31, not yet built |
| [`tints`](tints/README.md) | A block's grass, foliage or water tint can't vary by its position, as a mod's resolvers make it | Written for 3fb4c31 |
| [`screens`](screens/README.md) | A mod can't take a widget (the recipe book) from the game's screens or give its text fields another word rule | Filled here for 3fb4c31 |
| [`drips`](drips/README.md) | A native mod hears of no drip landing (where water or lava drips land) | Filled here for 3fb4c31 |
| [`tooltips`](tooltips/README.md) | A native mod can't draw an item tooltip's box (a gradient, a frame of its own sprites) | Filled here for 3fb4c31 |
| [`pickups`](pickups/README.md) | A native mod hears of no pickup (what the player or a mob just took from the ground) | Filled here for 3fb4c31 |
| [`rain-sounds`](rain-sounds/README.md) | A native mod can't hear or replace the rain's sound near the camera | Filled here for 3fb4c31 |
| [`takeover`](takeover/README.md) | A game's screen a mod swaps for its own as it opens (Key Binds, Advancements) is always the game's | Written for 3fb4c31 |
| [`particles`](particles/README.md) | A mod that brings its own particle types while the game runs can't have them drawn | Written for 3fb4c31 |
