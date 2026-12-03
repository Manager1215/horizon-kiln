// SPDX-License-Identifier: MIT
// Cancellable HEAD of `nether_exit_portal` (horizon-gaps, `portal-exit`; `NetherPortalBlock.getExitPortal`'s
// `PortalForcer.findClosestPortalPosition`): the exit a native mod answers for the trip, else Horizon's own search.
fn gap_nether_exit_head(
    game: &mut crate::game::Game<'_>,
    plan: &Plan,
) -> std::ops::ControlFlow<Option<FoundRectangle>> {
    match crate::game::gap_portal_exit::exit(game, plan) {
        Some(found) => std::ops::ControlFlow::Break(Some(found)),
        None => std::ops::ControlFlow::Continue(()),
    }
}
