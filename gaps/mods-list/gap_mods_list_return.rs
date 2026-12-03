// SPDX-License-Identifier: MIT
// RETURN of `mods` (horizon-gaps, `mods-list`): the list of trait mods, a placeholder alone when it is empty
// (gap_mods_list.rs).
fn gap_mods_list_return(
    value: &'static [Box<dyn Hooks>],
) -> &'static [Box<dyn Hooks>] {
    crate::game::gap_mods_list::list(value)
}
