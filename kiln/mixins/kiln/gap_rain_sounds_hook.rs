// SPDX-License-Identifier: MIT
// Cancellable HEAD of `Audio::play_unshared` (horizon-gaps, `rain-sounds`; `ClientLevel.tickWeatherEffects`'s
// `playLocalSound` of the rain): while a native mod plays the rain's sounds, Horizon's are noted for it and not played
// (gap_rain_sounds.rs).
fn gap_rain_sounds_play(
    event: &str,
    at: Option<[f64; 3]>,
    volume: f32,
    pitch: f32,
) -> std::ops::ControlFlow<()> {
    if self::gap_rain_sounds::taken(event, at, volume, pitch) {
        std::ops::ControlFlow::Break(())
    } else {
        std::ops::ControlFlow::Continue(())
    }
}
