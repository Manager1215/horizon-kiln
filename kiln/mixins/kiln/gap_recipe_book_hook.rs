// SPDX-License-Identifier: MIT
// Cancellable HEAD of `Game::active_book` (horizon-gaps, `screens`), the one question every part of the game's recipe
// book asks (its button, its panel, its clicks, keys and drags, the inventory's shift beside it, the ghost recipe):
// with `recipe_book` taken away by a mod (gap_screens.rs), the open screen has no book; else the game's answer.
fn gap_active_book(game: &crate::game::Game<'_>) -> std::ops::ControlFlow<Option<BookType>> {
    let _ = game;
    if horizon_client::ui::gap_screens::hidden("recipe_book") {
        std::ops::ControlFlow::Break(None)
    } else {
        std::ops::ControlFlow::Continue(())
    }
}
