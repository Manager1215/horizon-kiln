# packs: data packs a native mod adds to every world from outside the world's folder

**Status:** filled by this module on Horizon Nightly 2026-11-04 (3fb4c31). Built and tested: not yet (see "Its test").

## What Horizon lacks

Game version 26.3, Horizon Nightly 2026-11-04 (3fb4c31).

Horizon reads a world's data packs from the world's own `datapacks` folder (and the Create World screen's temporary
one) in Rust, and a native mod has no point where it can add packs from elsewhere. In the game a mod adds a pack source
to the world's `PackRepository` (`ServerPacksSource.createPackRepository`, `PackRepository.discoverAvailable`) and can
make its packs required. Mods seen stopping here: Global Packs (a modpack's `global_packs/required_data`,
`optional_data`, and the folders its config names).

## How the module fills it

One support module and two hooks, no change to Horizon's source:

- `gap_packs.rs`, a public child module of `horizon_client_render::datapack`: the packs a native mod adds (`set`, or
  `read` of a JSON file another process wrote: `{"data_packs": [{"path", "required"}]}`), each a folder with a
  `pack.mcmeta` or a zip, required or only available.
- `gap_global_packs_hook.rs`, a RETURN hook on `datapack::discover_folder`: every world's packs, and Create World's,
  get the added ones as `file/<file name>`, after the folder's own; a world's own pack of the same name wins. A new
  `file/` pack is on until the world turns it off, as Horizon does for a world's own.
- `gap_required_packs_hook.rs`, a RETURN hook on `datapack::enabled_ids`: a required pack is on in every world, even
  one whose saved list turned it off.

Who lists the packs is the native mod's business. Kiln, which runs Java (Fabric) mods, lists what the mods' own pack
sources give: before the game reads `options.txt` it makes a world's repository once, with the mods' mixins in it, in
a short Java process, and sets the packs from what the sources gave.

## How to turn it on

Add the module's `horizon-mixin.toml` to a mod bundle built for 3fb4c31, and set the packs from a native mod
(`horizon_client_render::datapack::gap_packs::set`) before a world loads. With none set both points do what Horizon
does.

## Its test

`cargo test -p horizon-client-render gap_packs` (in a build with the module): the packs' JSON, which are added and which
turned on. In the game: a pack in a modpack's global folder is on in a new world and in an old one.

## What is still missing

- Resource packs from outside the game's `resourcepacks` folder (Global Packs' `Minecraft.<init>` mixin, the client's
  repository): not looked at.
- A required pack is on, but the Data Packs screen still lets the player move it to the left; it comes back on the
  next load.
- The packs' order: they come after the world's own, whatever position a mod asked for.
