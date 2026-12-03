// SPDX-License-Identifier: MIT
// Cancellable HEAD of `Chat::add_recent` (horizon-gaps, `chat`; `ChatComponent.addRecentChat`): with another cap than
// the game's 100 sent messages, the message joins the history as Horizon adds it, trimmed to that cap (gap_chat.rs).
// The function logs with `log::error!`, which a hook that rewrites its body can't take on this Nightly's mixin tool.
fn gap_chat_recent(chat: &mut Chat, message: &str) -> std::ops::ControlFlow<()> {
    if self::gap_chat::add_recent(chat, message) {
        std::ops::ControlFlow::Break(())
    } else {
        std::ops::ControlFlow::Continue(())
    }
}
