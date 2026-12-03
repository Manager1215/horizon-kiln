// SPDX-License-Identifier: MIT
// RETURN of `Chat::layout` (horizon-gaps, `chat`; `ChatComponent.extractRenderState`): with a new line's intro set,
// the chat's draws moved by the intro's offset at the newest line's age (gap_chat.rs).
fn gap_chat_layout(chat: &Chat, ticks: f32, value: Vec<GuiDraw>) -> Vec<GuiDraw> {
    self::gap_chat::layout(chat, ticks, value)
}
