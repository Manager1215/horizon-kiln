// SPDX-License-Identifier: MIT
// RETURN of `portal_plan` (horizon-gaps, `portal-exit`; `NetherPortalBlock.getPortalDestination`'s plan): the trip's
// entry portal and approximate exit, for the player's trip that may follow (gap_portal_exit.rs).
fn gap_portal_plan_return(value: Plan, game: &crate::game::Game<'_>, entry: BlockPos) -> Plan {
    crate::game::gap_portal_exit::planned(game, entry, &value);
    value
}
