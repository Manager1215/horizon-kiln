// SPDX-License-Identifier: MIT
// Cancellable HEAD of `OptionsUi::push` (horizon-gaps, `takeover`), the one way every options page opens (a button,
// the keyboard, the control socket's `show`): the Key Binds page stays closed when a mod takes vanilla's
// `KeyBindsScreen` (gap_takeover.rs), and the mod opens its own over the options; else the game's page.
fn gap_takeover_page(page: Page) -> std::ops::ControlFlow<()> {
    if page == Page::KeyBinds && crate::ui::gap_takeover::take("key_binds") {
        std::ops::ControlFlow::Break(())
    } else {
        std::ops::ControlFlow::Continue(())
    }
}
