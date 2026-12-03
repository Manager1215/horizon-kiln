// SPDX-License-Identifier: MIT
// horizon-gaps `tooltips`: a native mod draws an item tooltip's box itself (its background, border and frame) in place
// of Horizon's. A child module of `horizon_client::game` (the box is `Game::tooltip_box`); README.md says what Horizon
// lacks.
use super::Game;
use std::sync::Mutex;

/// A native mod's box for an item's tooltip: the game, the stack, the batch the tooltip goes into, and the tooltip's
/// text area `[x, y, w, h]` in GUI pixels (Horizon's own box reaches 4 pixels past it on each side). True when it drew
/// the box: Horizon's is then left out. The tooltip's text and pictures are drawn over it after, as Horizon's.
pub(super) type TooltipBox = for<'a, 'b, 'c, 'd> fn(
    &'a Game<'b>,
    &'c horizon_client::items::ItemStack,
    &'d mut horizon_client::hud::HudBatch,
    [f32; 4],
) -> bool;

/// The boxes native mods registered, in the order they did.
static BOXES: Mutex<Vec<TooltipBox>> = Mutex::new(Vec::new());

/// Registers `draw` for every item tooltip's box from now on; registering it again does nothing.
pub(super) fn listen(draw: TooltipBox) {
    if let Ok(mut boxes) = BOXES.lock()
        && !boxes.iter().any(|f| *f as usize == draw as usize)
    {
        boxes.push(draw);
    }
}

/// The head of `tooltip_box`: whether a native mod drew the box of the tooltip of `stack` (the first to answer true).
/// A tooltip of no stack (a widget's lines) is always Horizon's.
pub(super) fn draw(
    game: &Game<'_>,
    stack: Option<&horizon_client::items::ItemStack>,
    batch: &mut horizon_client::hud::HudBatch,
    rect: [f32; 4],
) -> bool {
    let Some(stack) = stack else {
        return false;
    };
    let boxes: Vec<TooltipBox> = match BOXES.lock() {
        Ok(b) if !b.is_empty() => b.clone(),
        _ => return false,
    };
    boxes.iter().any(|f| f(game, stack, batch, rect))
}

#[cfg(test)]
mod tests {
    use super::*;

    fn never(
        _: &Game<'_>,
        _: &horizon_client::items::ItemStack,
        _: &mut horizon_client::hud::HudBatch,
        _: [f32; 4],
    ) -> bool {
        false
    }

    #[test]
    fn a_box_is_registered_once() {
        listen(never);
        listen(never);
        let n = BOXES
            .lock()
            .unwrap()
            .iter()
            .filter(|f| **f as usize == never as TooltipBox as usize)
            .count();
        assert_eq!(n, 1);
    }
}
