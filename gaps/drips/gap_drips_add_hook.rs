// SPDX-License-Identifier: MIT
// HEAD of `ParticleEngine::add` (horizon-gaps, `drips`; `ClientLevel.addParticle`): the landing particle of the drip
// being ticked is where it landed (gap_drips.rs).
fn gap_drips_add(options: &ParticleOptions, at: [f64; 3], v: [f64; 3]) {
    self::gap_drips::added(options, at, v);
}
