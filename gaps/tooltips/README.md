# tooltips: a native mod draws an item tooltip's box

**Status:** written for Horizon Nightly 2026-11-04 (3fb4c31), not yet built (see "Its test").

## What Horizon lacks

Game version 26.3, Horizon Nightly 2026-11-04 (3fb4c31).

Horizon draws an item's tooltip in Rust (`Game::tooltip_box`, then its lines, a bundle's contents and a native mod's
picture). Its native hooks reach the box's three colours (`native_tooltip_color`: one background, the border's top and
bottom) and a picture under the lines (`native_tooltip_component`), but not the box itself: a mod can't give it a
gradient background, a frame of its own sprites around it, or a shadow. In the game a mod changes
`TooltipRenderUtil.extractTooltipBackground` and draws after `GuiGraphicsExtractor.tooltip`. Mods seen stopping here:
Legendary Tooltips (its ornate frames by rarity, through Iceberg's tooltip events).

## How the module fills it

One support module and one hook, no change to Horizon's source:

- `gap_tooltips.rs`, a child module of `horizon_client::game`: native mods register a box drawer (`listen`), which
  gets the game, the stack, the tooltip's batch and its text area (`[x, y, w, h]`, GUI pixels) and says whether it
  drew the box.
- `gap_tooltip_box_hook.rs`, a cancellable HEAD hook on `Game::tooltip_box`: for an item's tooltip (a stack), the first
  drawer that answers true draws the box and Horizon's is left out; the lines, a bundle's contents and a picture are
  still drawn over it by Horizon. A tooltip of no stack is Horizon's.

## How to turn it on

Add the module's `horizon-mixin.toml` to a mod bundle built for 3fb4c31 and register a drawer from a native mod
(`crate::game::gap_tooltips::listen`). With none registered every box is Horizon's (one lock a tooltip).

## Its test

`cargo test -p horizon-client gap_tooltips` (in a build with the module): a drawer is registered once. In the game: a
drawer that fills the area red makes every item tooltip's box red, the text over it as before; a widget's tooltip
stays Horizon's.

## What is still missing

- The box's size is Horizon's: a mod that adds space to the tooltip (Legendary Tooltips' large item beside the name,
  its centred title) can't, since the lines are laid out before the box.
- Tooltips of no stack (widgets, the server list) have no drawer.
