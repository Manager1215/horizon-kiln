// SPDX-License-Identifier: MIT
// Cancellable HEAD of `Chat::push_message` (horizon-gaps, `chat`; `ChatComponent.addMessageToQueue`): with another
// cap than the game's 100 messages, the message is added as Horizon adds it and the messages are trimmed to that cap
// (gap_chat.rs). The function logs with `println!` and `&format!`, which a hook that rewrites its body can't take on
// this Nightly's mixin tool, so its constant can't be changed in place.
fn gap_chat_push(
    chat: &mut Chat,
    font: &crate::font::Font,
    message: &Message,
    focused: bool,
) -> std::ops::ControlFlow<()> {
    if self::gap_chat::push(chat, font, message, focused) {
        std::ops::ControlFlow::Break(())
    } else {
        std::ops::ControlFlow::Continue(())
    }
}
