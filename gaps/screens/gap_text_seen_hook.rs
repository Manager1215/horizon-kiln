// SPDX-License-Identifier: MIT
// HEAD of `ui::EditBox::set_cursor` (horizon-gaps, `screens`): an edit box's cursor moves after each insert, delete
// and click, so its text is seen here, and a mod's word table for it is asked for before a word move needs it
// (gap_screens.rs). Reads only.
fn gap_text_seen(edit: &EditBox) {
    self::gap_screens::seen(&edit.value);
}
