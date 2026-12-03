# particles: a mod's own particle types at run time

**Status:** written for Horizon Nightly 2026-11-04 (3fb4c31), built and tried in the game with Kiln (Visuality). Not
yet checked against newer Nightlies.

## What Horizon lacks

Game version 26.3, Horizon Nightly 2026-11-04 (3fb4c31).

A mod registers its own particle types (a `SimpleParticleType` under its namespace) and names each type's frames in
`assets/<namespace>/particles/<name>.json`; the game's particle engine draws the type with those frames. Horizon's
particle engine (`horizon_client_render::particles::ParticleEngine`) draws a native mod's own type
(`ParticleOptions::named`) only when its set was in the resource root when the game started: it reads
`assets/<namespace>/particles/*.json` once, and packs `textures/particle/*.png` into the GUI atlas then. A mod that
brings its particles while the game runs (a Java mod's jar, read by a loader inside the game) has no way to give the
engine a set, so its particles are never drawn. Mods seen stopping here: Visuality (sparkles, bones, feathers, slime
blobs, water circles).

## How the module fills it

`gap_particles.rs`, a public child module of `horizon_client_render::particles`
(`horizon_client::particles::gap_particles`), no hooks and no change to Horizon's source:

- `add_set(engine, name, sprites)`: each sprite by its name, its place in the GUI atlas and whether it is
  translucent goes into the engine's sprites, then the set under the type's name, so `ParticleOptions::named(name)`
  draws it as the engine draws a native mod's set with no behaviour of its own (a billboard, 20 to 40 ticks, a random
  frame). A name that is the game's own type, or a set the engine has, is left as it is.
- `has_set(engine, name)`: whether the engine draws that type. The engine forgets added sets when the GUI atlas is
  built again (a resource pack's change): a mod asks each frame and adds them again.

The sprites must already be in the GUI atlas: a native mod puts its pictures into its mod image (`native_mod_image`)
and passes each picture's part of that slot.

## How to turn it on

This folder is a native-mod bundle (`horizon-mixin.toml`): build it into the game with Horizon's native-mod tools
like any other (`native.py build`, from the horizon-mods repository), and call `add_set` from a native mod.
[horizon-kiln](https://github.com/Manager1215/horizon-kiln) carries the same file in its own bundle and gives it the
Java mods' particle sets; with Kiln in, don't add this one too (the module would be there twice).

## Its test

Kiln's in-game try of Visuality (`catalogue/tried.json`): the player in golden armour, seen from behind, and Kiln's
log saying the engine draws `visuality:sparkle`.

## What is still missing

The mod's own particle behaviour (its class's movement, size, colour and frame animation): an added set is drawn with
the engine's default behaviour. Types with options of their own (not a `SimpleParticleType`).
