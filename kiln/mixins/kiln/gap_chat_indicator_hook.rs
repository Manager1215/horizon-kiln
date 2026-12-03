// SPDX-License-Identifier: MIT
// Before `Game::draw_chat` draws the chat (horizon-gaps, `chat`): the lines' indicator bar as set over the game's
// setting, which the function has just put on the chat (gap_chat.rs, `indicator`; `GuiMessage.Line.tag` answering
// none in a mod's code).
fn gap_chat_indicator(game: &mut crate::game::Game<'_>) {
    horizon_client::chat::gap_chat::indicator(&mut game.ui.chat);
}
