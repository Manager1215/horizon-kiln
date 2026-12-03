# chat: how much the chat keeps, its indicator bar, a new line's intro, a message changed after it came

**Status:** filled by this module on Horizon Nightly 2026-11-04 (3fb4c31). Not yet checked against newer Nightlies.

## What Horizon lacks

Game version 26.3, Horizon Nightly 2026-11-04 (3fb4c31).

Horizon keeps and draws the chat itself (`horizon_client_render::chat::Chat`), in Rust. A mod that changes the
chat changes the game's `ChatComponent`, `GuiMessage` and `GuiMessage.Line`, which Horizon doesn't have, so what it
changes never reaches the chat the player sees:

- **How much the chat keeps.** The game keeps 100 messages, 100 wrapped lines and 100 sent messages (literal 100s in
  `ChatComponent.addMessageToQueue`, `addMessageToDisplayQueue` and `addRecentChat`); Horizon's `Chat` keeps the
  same 100s in `push_message`, `add_lines` and `add_recent`, with no way to change them. Mods seen stopping here:
  More Chat History (16384 of each).
- **The indicator bar.** A mod that makes `GuiMessage.Line.tag()` answer none takes away the bar at the left of a
  system message's lines. Horizon has its own setting for the bar (`hide_indicator`), which its `draw_chat` sets
  from the options each frame. Mods seen stopping here: Chat Animation (its default hides the bar).
- **A new line's intro.** A mod that moves the chat while a new message comes in, and fades the new line in (moving
  the pose around `ChatComponent.extractRenderState`'s inner call, changing the opacity `forEachLine` stores), has
  nothing to change in Horizon: its own "smooth chat" extra slides lines in from the left, as it wants, and only
  when the player turned it on. Mods seen stopping here: Chat Animation (up from 0.8 of a line, over 150 ms).
- **A message's content changed after it came.** A mod that changes the content of a message as it joins the chat
  (`ChatComponent.addMessage`'s `new GuiMessage`, `ChatListener.handleSystemMessage`'s `addServerSystemMessage`)
  changes a message Horizon has already shown. Mods seen stopping here: Chat Heads (the sender's head before a
  line; Horizon's text already draws a `{"object":"player"}` component's head).

## How the module fills it

`gap_chat.rs`, a public child module of `horizon_client_render::chat` (`horizon_client::chat::gap_chat`), keeps
what is set (`Look`): the three caps, whether the bar is hidden over the setting, and an intro as points
(`IntroPoint`: an age in milliseconds, an offset in GUI pixels outside the chat's scale, an opacity; linear between
them). It is set with `set_history`, `set_recent_history`, `set_indicator_hidden` and `set_intro`, and `replace`
gives a message, named by its arrival number (`Chat::received` counts them from 0), another content and wraps the
lines again. Nothing changes while nothing is set. Seven hooks, no change to Horizon's source:

- `gap_chat_push_hook.rs`, `gap_chat_lines_hook.rs`, `gap_chat_recent_hook.rs`: cancellable HEADs of
  `Chat::push_message`, `Chat::add_lines` and `Chat::add_recent`. With a cap other than 100 they do what Horizon's
  function does with that cap; with 100, Horizon's own runs. (The 100s can't be changed in place on this Nightly's
  mixin tool: the functions use `println!`, `&format!`, a closure or `log::error!`, which a hook that rewrites a
  function's body refuses.)
- `gap_chat_frame_hook.rs` (HEAD) and `gap_chat_layout_hook.rs` (RETURN) of `Chat::layout`: the frame's ticks, and
  the chat's draws moved by the intro's offset at the newest line's age, unless the chat is scrolled up.
- `gap_chat_alpha_hook.rs`, RETURN of `time_alpha`: the unfocused chat's fade times the intro's opacity at the
  line's age, by the frame's ticks (the fade itself gets whole ticks).
- `gap_chat_indicator_hook.rs`, before `Game::draw_chat` draws the chat: the bar as set, over the setting the
  function has just put on the chat.

A line's age is counted in the chat's ticks (50 ms each) with the frame's fraction, as Horizon's own smooth chat
counts it.

## How to turn it on

This folder is a native-mod bundle (`horizon-mixin.toml`): build it into the game with Horizon's native-mod tools
like any other (`native.py build`, from the horizon-mods repository). A native mod then calls the setters, e.g.
`horizon_client::chat::gap_chat::set_history(16384, 16384)`. [horizon-kiln](https://github.com/Manager1215/horizon-kiln)
carries the same files in its own bundle and sets them from the Java mods' code; with Kiln in, don't add this one
too (the hooks would run twice).

## Test

Unit tests inside `gap_chat.rs`, run by `cargo test -p horizon-client-render gap_chat` in the game's workspace with
the bundle applied: the caps (the game's 100 until set, then more, a lower one trimming), a message replaced by its
arrival number, an intro moving the chat and fading the new line in (none while scrolled up), and the bar over the
setting.

## Still missing

- **The intro's opacity in the open chat.** Horizon draws the focused chat opaque without calling its fade, so the
  intro's opacity shows only in the unfocused chat; the offset shows in both.
- **Per-line offsets.** The intro moves the whole chat by the newest line's age, as Chat Animation does; a mod that
  moves each line on its own needs another hook.
- **Rewrapping a long history.** Like the game's own `ArrayList`, Horizon inserts each line at the front: with
  thousands kept, a change of the chat's width or scale (which wraps every message again) takes a moment.
- **The chat screen's input field** (Chat Animation's sliding input box): Horizon's own chat screen, not this
  module's.
