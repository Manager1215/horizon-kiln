# screens: a widget taken away from the game's screens, the text fields' word rule

**Status:** written for Horizon Nightly 2026-11-04 (3fb4c31); not yet built or played against it.

## What Horizon lacks

Game version 26.3, Horizon Nightly 2026-11-04 (3fb4c31).

Horizon draws and runs the game's own screens in Rust: the inventory and every container, the recipe book, the chat,
the text fields, the title's and the options' screens. Its native-mod API (API 78 and 326) lets a mod draw over a
screen and take its input before the game, but not change what the screen itself has:

- **A widget of the game's taken away.** In 26.3 a mod removes a vanilla widget by refusing it in
  `Screen.addRenderableWidget` or taking it out after `init`. Horizon's recipe book (its button, its panel, its
  clicks and keys) is always there on the inventory, the crafting table and the furnaces. Mods seen stopping here:
  Not Enough Recipe Book (removes the book and its button).
- **The text fields' word rule.** 26.3's `EditBox.getWordPosition` decides where Ctrl+Left and Ctrl+Right stop, where
  Ctrl+Backspace deletes to and what a double click selects. Horizon's `ui::word_position` is vanilla's rule (words
  part at spaces only), with no way for a mod to give another. Mods seen stopping here: Better Selection (words also
  part at `_`, `-`, `.`, digits and case changes).

## How the module fills it

One support module and three hooks, no change to Horizon's source:

- `gap_screens.rs`, a public child module of `horizon_client_render::ui`, std only: the widgets a mod took away by
  vanilla's name (`hide`, `hidden`; `recipe_book` so far), and the word rule as a mod gives it. The game asks a word
  position synchronously and never waits on a mod, so the rule comes as a table per text (each position's word to the
  left and to the right, `set_words`); the module asks for a text's table the first time it meets the text
  (`take_wanted`) and answers from it once it is there. `set_word_rule(true)` turns this on; until a table is there,
  and with the rule off, Horizon's own rule answers.
- `gap_word_hook.rs`, a cancellable HEAD hook on `ui::word_position`, the one function every one-line text field
  moves by (the chat's `TextField` and every `EditBox`: creative search, anvil, sign, recipe book search, the
  title's and the options' fields): the mod's table when there is one.
- `gap_text_seen_hook.rs`, a HEAD hook on `ui::EditBox::set_cursor`, which follows every insert, delete and click: the
  box's text is seen, so its table is asked for before a word move needs it. (The chat's field asks at its first word
  move on a new text, which the game's rule answers.)
- `gap_recipe_book_hook.rs`, a cancellable HEAD hook on `Game::active_book`, the question every part of the recipe
  book asks first (its button, panel, clicks, keys, drags, the window's shift beside it): with `recipe_book` hidden the
  open screen has no book.

A mod (Kiln, for Java mods) fills the state: `hide("recipe_book", true)` when the mod's screen refused the button;
`set_word_rule(true)` and `set_words(text, left, right)` from the mod's own word code.

## How to turn it on

Add the module's `horizon-mixin.toml` to a mod bundle built for 3fb4c31 and fill the state from that bundle's code.
On its own the module changes nothing: no widget is hidden and the word rule is off.

## Its test

`kiln/tests/gap_screens.rs` (in horizon-kiln) includes `gap_screens.rs` as it is: a widget hidden and shown again;
with the rule off nothing is asked; with it on, a text's table asked once, used once there (one and two words, a
position past the end), tables of another length refused, the last few texts kept, the rule withdrawn.

## What is still missing

- Other widgets of the game's screens: the creative tabs, the inventory's other buttons, the title and options
  screens' buttons. Each is one name in `WIDGETS` and a hook where the game asks for it.
- A mod's own widget placed among the game's (Crafting Tweaks' buttons draw over the screen already, through the
  native API's drawing and input hooks; their clicks reach the game's menu as clicks).
- A screen taken over whole: a mod's list in place of the game's key binds (Controlling) or world list (Cherished
  Worlds), the reload overlay (Rrls), the experimental-settings question (Yeetus Experimentus), the pack screen's
  warnings (No Resource Pack Warnings). Those need a hook where Horizon opens the screen; it has no single place to
  open one (91 assignments of its screen state), so each screen needs its own.
- A book page's word rule (`multiline_word_position`).
