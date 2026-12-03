# drips: where a falling drip landed

**Status:** filled for Horizon Nightly 2026-11-04 (3fb4c31), built and tried in the game with Kiln (Drip Sounds). Not
yet checked against newer Nightlies.

## What Horizon lacks

Game version 26.3, Horizon Nightly 2026-11-04 (3fb4c31).

Under a block with water or lava above it, the game drips: a hanging drip, then a falling one
(`DripParticle.FallAndLandParticle`) that, when it lands, adds its landing particle (a splash, a lava or honey
landing) in `postMoveUpdate`. A mod may change what a landing does there, and then a drip landing sounds, or does
anything else the mod decides. Horizon's drips are its own Rust particles
(`horizon_client_render::particles::ParticleEngine::tick_particle`): it plays only the game's own sounds of dripstone
and honey, and a native mod hears of no landing. Mods seen stopping here: Drip Sounds (a dripstone drip's sound where
plain water and lava drips land).

## How the module fills it

`gap_drips.rs`, a public child module of `horizon_client_render::particles` (`horizon_client::particles::gap_drips`),
keeps the landings noted, up to 256, the oldest dropped first. Two hooks, no change to Horizon's source:

- `gap_drips_tick_hook.rs`, HEAD of `ParticleEngine::tick_particle`: the particle about to tick is noted when it is
  a falling drip that lands (its fluid, its landing particle, whether Horizon sounds it, where it is).
- `gap_drips_add_hook.rs`, HEAD of `ParticleEngine::add`: the noted drip's landing particle, added unmoving within
  4 blocks of it, is its landing; taken once, so another particle added after it is not.

Each landing says the drip's fluid (none, water, lava), where it landed, and whether Horizon played a sound for it
(dripstone's and honey's drips: in the game these are subclasses whose own `postMoveUpdate` replaces
`FallAndLandParticle`'s).

## How to turn it on

This folder is a native-mod bundle (`horizon-mixin.toml`): build it into the game with Horizon's native-mod tools
like any other (`native.py build`, from the horizon-mods repository). A native mod then calls
`horizon_client::particles::gap_drips::set_on(true)` and takes `take_landed(n)` each tick.
[horizon-kiln](https://github.com/Manager1215/horizon-kiln) carries the same files in its own bundle and answers with
the Java mods' mixins into `FallAndLandParticle.postMoveUpdate`; with Kiln in, don't add this one too (the hooks would
run twice).

## Test

Unit tests inside `gap_drips.rs`, run by `cargo test -p horizon-client-render gap_drips` in the game's workspace with
the bundle applied: nothing while off; a falling drip's splash where it landed noted once; another type, a moving
particle, one far away or after another particle's tick not; a dripstone drip noted as sounded; the newest 256 kept.

## Still missing

- **Drips that don't land.** A drip that falls into its own fluid, or lives out its lifetime, is no landing, as in
  the game (`postMoveUpdate` isn't where it goes).
- **How often it drips.** The game's chance and range of drips (`ClientLevel.doAnimateTick`, `animateTick`) are
  Horizon's own; a mod changing them is not reached here.
