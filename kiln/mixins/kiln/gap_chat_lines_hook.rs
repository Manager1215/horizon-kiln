// SPDX-License-Identifier: MIT
// Cancellable HEAD of `Chat::add_lines` (horizon-gaps, `chat`; `ChatComponent.addMessageToDisplayQueue`): with another
// cap than the game's 100 lines, the message's lines are wrapped as Horizon wraps them and the lines are trimmed to
// that cap (gap_chat.rs). The function wraps in a closure, which a hook that rewrites its body can't take on this
// Nightly's mixin tool.
fn gap_chat_lines(
    chat: &mut Chat,
    font: &crate::font::Font,
    message: &Message,
    focused: bool,
) -> std::ops::ControlFlow<()> {
    if self::gap_chat::add_lines(chat, font, message, focused) {
        std::ops::ControlFlow::Break(())
    } else {
        std::ops::ControlFlow::Continue(())
    }
}
