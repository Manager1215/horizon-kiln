// SPDX-License-Identifier: MIT
// HEAD of `native_player_portal` (horizon-gaps, `portal-exit`): a player about to go through a portal; a Nether
// portal's trip is remembered for its exit and heard by the mods (gap_portal_exit.rs).
fn gap_player_portal_head(game: &mut crate::game::Game<'_>, player: u128, from: &str, to: &str, cause: &str) {
    crate::game::gap_portal_exit::departing(game, player, from, to, cause);
}
