# rain-sounds: the rain's sound near the camera

**Status:** filled for Horizon Nightly 2026-11-04 (3fb4c31), written for Kiln (CoolRain). Not yet checked against
newer Nightlies.

## What Horizon lacks

Game version 26.3, Horizon Nightly 2026-11-04 (3fb4c31).

While it rains, the game's `ClientLevel.tickWeatherEffects` plays the rain's sound (`weather.rain`, or the quieter
`weather.rain.above` under a roof) at the last raining column it met near the camera, more often the longer it has
been quiet, through `playLocalSound`. A mod may replace that sound (by the block the rain falls on: metal, glass,
cloth) or add its own beside it. Horizon plays the rain's sound in Rust (`horizon_client::game::render_tick`, through
`Audio::play_unshared`), and a native mod can neither hear nor change it. Mods seen stopping here: CoolRain (rain on
metal, glass and cloth sounds as each).

## How the module fills it

`gap_rain_sounds.rs`, a public child module of `horizon_client_render::audio` (`horizon_client::audio::gap_rain_sounds`),
keeps the rain sounds noted, up to 8, the oldest dropped first. One hook, no change to Horizon's source:

- `gap_rain_sounds_hook.rs`, a cancellable HEAD of `Audio::play_unshared` (a sound for this client only, as
  `playLocalSound`): while the gap is on, a rain sound with a place is noted (its event, place, volume and pitch) and
  not played; every other sound is Horizon's, and the rain's too while the gap is off.

Horizon's choice of when and where it rains, and which of the two sounds, stays its own.

## How to turn it on

This folder is a native-mod bundle (`horizon-mixin.toml`): build it into the game with Horizon's native-mod tools
like any other (`native.py build`, from the horizon-mods repository). A native mod then calls
`horizon_client::audio::gap_rain_sounds::set_on(true)`, takes `take(n)` each tick and plays each rain sound (or one
of its own) itself, through `Audio::play` (which the hook doesn't take).
[horizon-kiln](https://github.com/Manager1215/horizon-kiln) carries the same files in its own bundle and plays them
through the Java mods' mixins into `ClientLevel.tickWeatherEffects`; with Kiln in, don't add this one too (the hook
would run twice).

## Test

Unit tests inside `gap_rain_sounds.rs`, run by `cargo test -p horizon-client-render gap_rain_sounds` in the game's
workspace with the bundle applied: nothing taken while off; other sounds and a rain sound with no place left to
Horizon; the rain's sounds oldest first, each given once; the newest 8 kept; turning off forgets.

## Still missing

- **A tick late.** A native mod plays the sound with its next tick, a twentieth of a second after Horizon would have.
