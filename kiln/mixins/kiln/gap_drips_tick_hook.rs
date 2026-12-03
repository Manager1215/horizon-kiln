// SPDX-License-Identifier: MIT
// HEAD of `ParticleEngine::tick_particle` (horizon-gaps, `drips`; `Particle.tick`): the particle about to tick, noted
// if it is a drip that falls and lands (gap_drips.rs).
fn gap_drips_tick(p: &Particle) {
    self::gap_drips::ticking(p);
}
