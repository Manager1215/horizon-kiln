# tints: a block's grass, foliage or water tint by its position

**Status:** written for Horizon Nightly 2026-11-04 (3fb4c31). Not yet checked against newer Nightlies.

## What Horizon lacks

Game version 26.3, Horizon Nightly 2026-11-04 (3fb4c31).

The game tints grass, leaves, leaf litter and water through `BiomeColors`' four resolvers, `(biome, x, z) ->
colour`, which `ClientLevel.calculateBlockTint` averages over the biome blend. A mod may give its own resolvers, and
then a block's colour depends on its position as the mod decides. Horizon's mesher tints a block by the biome blend
in Rust (`horizon_client_render::mesher::Tints::get`), with each biome's colours; a native mod may change those
colours per biome (`native_biome_colors`), never per position. Mods seen stopping here: Ambient Environment (grass
and water darkened by noise over x and z).

## How the module fills it

`gap_tints.rs`, a public child module of `horizon_client_render::mesher` (`horizon_client::mesher::gap_tints`),
keeps, by chunk column and kind (grass, foliage, dry foliage, water), what a resolver answered for each of the
column's 256 block columns, with Horizon's own colour there. One hook, no change to Horizon's source:

- `gap_tints_hook.rs`, RETURN of `Tints::get`: Horizon's blended colour with the column's answer on it. Where the
  blend gives Horizon's colour of the answer (inside a biome), the resolver's colour; elsewhere (a border's blend,
  another height) each channel scaled as the resolver scaled Horizon's colour there. A column with no answer keeps
  Horizon's colour and is noted, with Horizon's colour of each block the mesher met.

The answers come from outside, a column at a time: `take_wanted(n)` gives the columns noted, the first met first,
each once; whoever holds the resolvers answers with `set_column(kind, chunk, base, tint)` and remeshes the column's
sections (`world.dirty_sections.insert((x, section, z))`). `set_kinds` turns kinds on (nothing is noted or changed
while none is, and the hook costs one atomic load); `clear` forgets everything (another world or dimension), `forget`
one column (unloaded).

## How to turn it on

This folder is a native-mod bundle (`horizon-mixin.toml`): build it into the game with Horizon's native-mod tools
like any other (`native.py build`, from the horizon-mods repository). A native mod then calls
`horizon_client::mesher::gap_tints::set_kinds(1 << gap_tints::GRASS)`, answers `take_wanted` each tick and remeshes
what it answered; once after `set_kinds`, it rebuilds every loaded section, as a change of the biome blend does.
[horizon-kiln](https://github.com/Manager1215/horizon-kiln) carries the same files in its own bundle and answers from
the Java mods' resolvers; with Kiln in, don't add this one too (the hook would run twice).

## Test

Unit tests inside `gap_tints.rs`, run by `cargo test -p horizon-client-render gap_tints` in the game's workspace with
the bundle applied: nothing while no kind is on, a column noted once with Horizon's colours, answered and shaded
(Horizon's colour becomes the resolver's, another colour scaled as it), forgotten and asked again.

## Still missing

- **The far terrain.** Horizon's level-of-detail meshes (`lod::mesh`) tint by biome on their own path; they keep
  Horizon's colours.
- **The biome.** The answer is taken against Horizon's colour of each block, not the biome itself: a resolver that
  decides by the biome's name or climate, not its colour, is asked with a biome it can't tell apart.
- **Answer time.** A column shows the mod's colours once answered and remeshed, a tick or a few after it first shows.
