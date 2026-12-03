# questions: experimental settings and packs for another version, answered by a native mod

**Status:** filled by this module on Horizon Nightly 2026-11-04 (3fb4c31). Built and tested: not yet (see "Its test").

## What Horizon lacks

Game version 26.3, Horizon Nightly 2026-11-04 (3fb4c31).

Horizon asks the game's questions before a world or a pack in Rust, and a native mod has no point where it can answer
them. In the game a mod changes them with a mixin into the screen's method; in Horizon nothing runs there.

- **An experimental world opens with a backup question** (`WorldOpenFlows.openWorldCheckWorldStemCompatibility`:
  "Worlds using Experimental Settings are not supported"). Mods seen stopping here: Yeetus Experimentus.
- **Data packs that need experimental features ask to confirm** (`CreateWorldScreen.tryApplyNewDataPacks`, the
  Data Packs screen's Done while creating a world). Mods seen stopping here: Yeetus Experimentus.
- **A pack made for another game version is marked incompatible** and asks to confirm before it is selected
  (`TransferableSelectionList.PackEntry`: its label, its frame and `handlePackSelection`). Mods seen stopping here:
  No Resource Pack Warnings.

## How the module fills it

One support module and three hooks, no change to Horizon's source:

- `gap_questions.rs`, a public child module of `horizon_client_render::pack_screen` (the lowest crate the three
  points share): the answers a native mod gives (`set`, or `read` of a JSON file another process wrote), one per
  question, each `None` (Horizon asks, as the game does) or `Some(false)` (the mod's code doesn't ask). An answer only
  takes a question away; it never adds one.
- `gap_unstable_world_hook.rs`, a RETURN hook on `save::world_gen_unstable`: the world reads as stable for the question
  when the answer says so.
- `gap_experimental_packs_hook.rs`, a cancellable HEAD hook on `Title::offer_data_packs`: the picked packs apply at
  once, as Horizon applies a selection without feature packs.
- `gap_incompatible_pack_hook.rs`, a HEAD hook on `PackScreen::populate`: the screen's packs read as compatible before
  its lists are filled, so neither the label nor the confirm comes.

Who answers is the native mod's business. Kiln, which runs Java (Fabric) mods, answers with what the mods' own mixins
make the game's methods do: before the game reads `options.txt` it runs those methods once, with the mods' mixins in
them, in a short Java process, and sets the answers from what they did.

## How to turn it on

Add the module's `horizon-mixin.toml` to a mod bundle built for 3fb4c31, and set the answers from a native mod
(`horizon_client_render::pack_screen::gap_questions::set`) before the title screen shows. With no answers set the
three points do what Horizon does.

## Its test

`cargo test -p horizon-client-render gap_questions` (in a build with the module): the answers' rules and their JSON.
In the game: a world created with an experimental data pack opens with no backup question once a mod answered so.

## What is still missing

- The questions asked while creating a world from the Experiments screen (`WorldOpenFlows.confirmWorldCreation`),
  if Horizon asks one there: not looked at yet.
- `Options.loadSelectedResourcePacks` keeping an incompatible resource pack that `options.txt` names: not looked at.
