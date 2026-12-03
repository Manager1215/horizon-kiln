// SPDX-License-Identifier: MIT
// HEAD of `tick_mob_looting` (horizon-gaps, `mob-persistence`; `Mob.aiStep`'s looting): which mobs aren't persistent
// yet, for the loop's end (gap_mob_persistence.rs).
fn gap_mob_looting_head(game: &crate::game::Game<'_>) {
    crate::game::gap_mob_persistence::before(game);
}
