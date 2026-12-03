// SPDX-License-Identifier: MIT
// Cancellable HEAD of `Game::open_advancements` (horizon-gaps, `takeover`), where the advancements key and the pause
// menu's button open the game's advancements screen: it stays closed when a mod takes vanilla's `AdvancementsScreen`
// (gap_takeover.rs), and the mod opens its own; else the game's screen.
fn gap_takeover_advancements(from_pause: bool) -> std::ops::ControlFlow<()> {
    let _ = from_pause;
    if horizon_client::ui::gap_takeover::take("advancements") {
        std::ops::ControlFlow::Break(())
    } else {
        std::ops::ControlFlow::Continue(())
    }
}
