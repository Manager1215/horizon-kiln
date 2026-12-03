// SPDX-License-Identifier: MIT
// RETURN of `tick_mob_looting` (horizon-gaps, `mob-persistence`): each mob the loop made persistent (it picked up an
// item, `Mob.equipItemIfPossible`) stays so only as the native mods answer (gap_mob_persistence.rs).
fn gap_mob_looting_return(value: (), game: &mut crate::game::Game<'_>) {
    crate::game::gap_mob_persistence::after(game);
    value
}
