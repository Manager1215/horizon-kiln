// SPDX-License-Identifier: MIT
// Cancellable HEAD of `ui::word_position` (horizon-gaps, `screens`; vanilla's `EditBox.getWordPosition`), which every
// one-line text field of the game moves by (chat, creative search, anvil, sign, recipe book search, the title's and
// options' fields): a mod's word rule answers when it gave one for this text (gap_screens.rs); else the game's own.
fn gap_word_position(value: &str, dir: isize, from: usize) -> std::ops::ControlFlow<usize> {
    match self::gap_screens::word(value, dir, from) {
        Some(at) => std::ops::ControlFlow::Break(at),
        None => std::ops::ControlFlow::Continue(()),
    }
}
