// SPDX-License-Identifier: MIT
// HEAD of `PackScreen::populate` (horizon-gaps, `questions`; `TransferableSelectionList.PackEntry`): when a native mod
// answered that its code takes a pack made for another version as compatible, the screen's packs read as compatible
// before its lists are filled: no "incompatible" label or red frame, and selecting one asks nothing.
fn gap_incompatible_pack(screen: &mut PackScreen) {
    if self::gap_questions::answers().incompatible_pack == Some(false) {
        for pack in &mut screen.packs {
            pack.compat = Compat::Compatible;
        }
    }
}
