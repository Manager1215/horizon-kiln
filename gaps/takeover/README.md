# takeover: a game's screen a mod swaps for its own as it opens

**Status:** written for Horizon Nightly 2026-11-04 (3fb4c31).

## What Horizon lacks

Game version 26.3, Horizon Nightly 2026-11-04 (3fb4c31).

In 26.3 every screen the game opens goes through `Gui.setScreen`, and a mod that redesigns one of the game's screens
swaps it there: a `ModifyVariable` at the method's head returns the mod's screen when vanilla's comes. Horizon opens
and draws its screens in Rust (its options pages, its advancements screen), so no such swap is ever asked, and its
native-mod API only hears of a screen once it is open (`screen_opening`, after the fact, not cancellable). Mods seen
stopping here:

- **Controlling** swaps vanilla's `KeyBindsScreen` (Options > Controls > Key Binds) for its own, with a search box,
  sorting, a filter for conflicting and unbound keys.
- **Better Advancements** and **Paginated Advancements** swap vanilla's `AdvancementsScreen` (the advancements key,
  the pause menu's button) for their own.

## How the module fills it

One support module and two hooks, no change to Horizon's source:

- `gap_takeover.rs`, a public child module of `horizon_client_render::ui`, std only: the screens a mod takes, by
  vanilla's screen (`set_taken`, `taken`; `key_binds` and `advancements`, `SCREENS`), and the ones the game left
  closed for a mod since it last asked (`take`, `take_asked`). The game never waits on a mod: which screens a mod
  takes is known before (a mod finds it out once, for example by handing its `Gui.setScreen` vanilla's screen with
  nothing shown), and the mod opens its own screen when it reads `take_asked`, as a native mod's screen (over the world,
  `native_mod_screen_open`) or drawn over the game's screen it was opened from.
- `gap_takeover_page_hook.rs`, a cancellable HEAD hook on `OptionsUi::push`, the one way every options page opens (a
  button, the keyboard, the control socket's `show`): the Key Binds page stays closed when `key_binds` is taken, and
  the options stay on the page it was opened from.
- `gap_takeover_advancements_hook.rs`, a cancellable HEAD hook on `Game::open_advancements`, where the advancements
  key and the pause menu's button open the game's screen: it stays closed when `advancements` is taken.

## How to turn it on

Add the module's `horizon-mixin.toml` (or its blocks) to a native mod's own and call `gap_takeover::set_taken` with
the screens it takes; read `take_asked` once a frame and open the mod's screen for each. With nothing taken the hooks
change nothing. [horizon-kiln](https://github.com/Manager1215/horizon-kiln) carries copies of these files in its
bundle and fills them from its Java mods (which mods' mixins swap which screen).

## Its test

`gap_takeover.rs`'s own test (a taken screen is left closed and asked for once; one not taken is the game's), run as
it is by horizon-kiln's `kiln/tests/gap_takeover.rs`.

## What is still missing

- Only these two screens: the other screens Horizon opens itself (statistics, the world list, the pack screen, the
  title and pause screens) have no hook here.
- A mod's screen opened over an options page closes back to that page; the game's page is never drawn under it.
