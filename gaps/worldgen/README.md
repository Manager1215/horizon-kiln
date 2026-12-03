# worldgen: structures of a mod's own types, placements, pool elements and processors

**Status:** filled by this module on Horizon Nightly 2026-11-04 (3fb4c31). Written against that source; not yet built
or played (the module's tests run in the game's workspace, below).

## What Horizon lacks

Game version 26.3, Horizon Nightly 2026-11-04 (3fb4c31).

Horizon's generator reads a world's data packs' structures, structure sets, template pools and processor lists, but
only of the types it implements. Mods for Minecraft register their own types in code, most of them small rules on
top of a vanilla type:

- **Structure types.** A structure whose `type` Horizon doesn't implement never starts. Most mods' own types are
  vanilla's jigsaw with a few start rules (Moog's Structure Lib's `moogs_structures_generic_jigsaw_structure`,
  AdoraBuild's `overworld_jigsaw_structure`, `nether_...` and `end_...`, Villages&Pillages'
  `village_witch_structure`): the same `start_pool`, `size`, `start_height` and `max_distance_from_center`.
- **Placements.** A structure set whose placement type Horizon doesn't implement places nothing. The libraries'
  placements are vanilla's random spread with extra rules (`moogs_structures:advanced_random_spread`,
  `yungsapi:enhanced_random_spread`, `repurposed_structures:advanced_random_spread`).
- **Pool elements.** Moog's `versioned_single_pool_element` and the like are vanilla's single element with a field
  more; Horizon doesn't place them.
- **Processors.** A processor list holding a processor type Horizon doesn't implement fails to decode
  (`invalid world generation field: structure processor type`), and with it every template pool that names the
  list: the structure doesn't generate at all, not even without that processor. Villages&Pillages' witch village
  stops here (`/place structure` answers "Failed to place structure"): its pillar, waterlog, flower pot, door and
  brewing stand processors are its Java code.
- **Density functions of code.** A density function type of a mod's own (Lithostitched's `fast_noise` and
  `cellular`, in its region files) stops the whole world: Horizon's generator refuses it (`unknown density type`), so
  no world loads with the mod's data at all (Terralith, which ships Lithostitched). The module puts the constant 0 in
  the node's place, in the packs' density function files and noise settings' noise routers: the world loads, and what
  the node gave (a region noise) is flat.
- **Block states in 26.3's form.** A noise settings file whose `default_block` or `default_fluid` is written
  `{"id": ..., "properties": ...}` (26.3's form, Incendium's Nether) stops its dimension: Horizon's generator reads
  only `{"Name": ..., "Properties": ...}` there ("invalid generator resources: block state"). The module renames
  the two keys.
- **Worldgen modifiers.** Lithostitched's modifiers (`data/<ns>/lithostitched/worldgen_modifier/`) add a mod's
  pool elements, processors and structure set entries to files that aren't the mod's (Enchanting Reimagined's
  enchantment house in vanilla's village houses): Lithostitched's Java applies them to the registries at a server's
  start, Horizon builds those itself, and its carry-over applies them only to the content mods it ports. A world's
  pack's modifiers never ran.
- **Lithostitched's processors inside processors.** Horizon reads Lithostitched's processors, but a condition's
  `then` or `else` holding one of a mod's code (CTOV's `modular_compat`) fails the whole list, and its `set_block`
  reads only `simple_state_provider` and `weighted_state_provider`, not 26.3's `simple` and `weighted`: CTOV's
  villages' town centres never generated. Its `delegating` element's `forced_count` is dropped.
- **Spread rules of code.** A mod that changes how far apart random spread structures are, by code on
  `RandomSpreadStructurePlacement` (Sparse Structures), has nothing in Horizon to act on.

Horizon's own carry-over (`horizon-port-pack`, for content mods it builds) rewrites the first three for Moog's and
Repurposed Structures' files when it ports a mod, and drops processors written in Java. A world's data pack, or a
mod that isn't ported, doesn't go through it.

## How the module fills it

One support module and two hooks, no change to Horizon's source:

- `gap_worldgen.rs`, a public child module of `horizon_world::worldgen::overrides` (std and serde_json only; not `structure::start`, whose `0. ..=1.` the mixin tool reprints as `0...=1.`):
  - `rewrite_bundles` reads a world's packs' structures, structure sets, template pools and processor lists, and
    rewrites what Horizon doesn't read as what it does: a structure of an unknown type with a `start_pool` becomes
    `minecraft:jigsaw`, its start rules (`valid_biome_radius_check`, `terrain_height_radius_check`,
    `allowed_terrain_height_range`, `cannot_spawn_in_liquid`, `y_allowance`) the game's `horizon:start_checks`, its
    terrain kernel (`enhanced_terrain_adaptation`) the game's `horizon:enhanced_terrain_adaptation`, its depth and
    reach kept inside the jigsaw codec's bounds; an unknown placement with a `spacing` and `separation` becomes
    `minecraft:random_spread` (Moog's 1.65 times wider, as its code spreads them), its world-origin distance and the
    sets it keeps away from under the game's `horizon:` keys; an unknown pool element ending in `single_pool_element`
    or `single_element`, with a `location`, becomes `minecraft:single_pool_element`; a structure library's processor
    or rule test the game runs under a type of its own (Repurposed Structures' and Moog's pillars, bottom pillars,
    fluid and air close-offs, waterlogging, mineshaft sky view and structure voids; Repurposed's matter phase,
    piece-origin distance and y value tests) takes that type, with the mod's fields, as Horizon's carry-over names
    them (a pillar's own list, which may name the list it is in, written in once); a rule whose test or block
    entity modifier is still a mod's code is left out of its rule processor; a processor of any other unknown type,
    in a list file or written inline in an element, becomes `minecraft:nop`, so the structure generates, its pieces
    as their templates have them. (A list holding one test of a mod's type failed whole before: Repurposed's
    mineshafts never generated.)
  - `apply_modifiers` applies the packs' `add_template_pool_elements`, `add_processor_list_processors` and
    `add_structure_set_entries` modifiers as Lithostitched does: their entries appended to each target (the packs'
    file, else the game's prepared one, which then comes from the packs), by `priority` (lower first, 1000 when
    none), then in pack and file order; a modifier whose Fabric or NeoForge load conditions fail is left out (a mod
    counts as in when a pack has its namespace; a condition of a mod's own type fails). The other modifier types are
    counted and left. Inside processors, a condition's `then` and `else` and an `apply_random`'s inline lists are
    carried like a list; `set_block`'s `minecraft:simple` and `minecraft:weighted` providers take the names Horizon
    reads; a `delegating` element with a `forced_count` becomes Horizon's `guaranteed` of that count.
  - `set_spread_rule` takes a function from a random spread set (its id, structures, spacing and separation) to the
    spacing and separation the world uses; it is asked once per set. A native mod sets it: Kiln answers with the
    Java mods' own code.
  - `counts` says what was rewritten, by kind; the first of each kind is logged
    (`horizon-gaps worldgen: type <id>: generated as minecraft:jigsaw`, `... processor <id>: a mod's code ...`).
    That line is the module's probe.
- `gap_worldgen_hook.rs` and `gap_worldgen_creation_hook.rs`, RETURN hooks on the functions that gather a world's
  (and the Create screen's) packs' worldgen for the generator, `worldgen_overrides_of` and
  `creation_worldgen_overrides`: they read the same packs' modifier files (and the game's prepared pools, lists and
  sets, `<resources>/worldgen/<bundle>.json`), apply them, then rewrite; the changed files replace the packs' own. (The functions that decode a structure
  registry or a processor, `StructureRegistry::new` and `Processor::decode`, return `Result<Self, _>`, which this
  Nightly's mixin tool can't answer for.) Horizon's prepared bundles hold only types it reads; the spread rule
  reaches only the packs' sets for now.

Rules that change how the pieces are laid out (piece caps, burying, clipping to `y_allowance`, a Nether variant's
search for land) are not carried: the structure is laid out as vanilla's jigsaw lays it out.

## How to turn it on

Add the module's `horizon-mixin.toml` to a mod bundle built for 3fb4c31. A structure, set, element or processor of
a type Horizon reads is never touched, so on a Nightly that reads more of them the module does less; switch it off
once Horizon reads the types the mods use.

## Test

Unit tests inside `gap_worldgen.rs`, run by `cargo test -p horizon-world gap_worldgen` in the game's workspace with
the bundle applied: a Moog's jigsaw to vanilla's with its start checks, terrain kernel and clamped reach; Horizon's
own types and a type without a pool left alone; YUNG's and Moog's spreads to random spread (Moog's wider, its
exclusion zone kept); the spread rule asked once per set; versioned single elements in a pool and inside a list
element; the bundles that changed coming back, a mod's processors as no-ops in a list file and inline. Kiln runs them
with its library's tests too (`kiln/src/lib.rs`).

## Still missing

- **Processors run.** A mod's processor is a no-op here; the pieces keep their templates' blocks (no pillars under a
  house, no random flower in a pot). Running the mod's own processor needs its Java at the generator's threads, with
  the blocks around the piece.
- **Structure types that aren't jigsaws** underneath (a type with its own piece code) still don't start.
- **Layout rules** of the libraries' jigsaws (above).
