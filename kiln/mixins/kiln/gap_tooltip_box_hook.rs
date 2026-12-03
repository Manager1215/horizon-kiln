// SPDX-License-Identifier: MIT
// Cancellable HEAD of `Game::tooltip_box` (horizon-gaps, `tooltips`; the game's `TooltipRenderUtil
// .extractTooltipBackground` and what a mod draws around it, Legendary Tooltips' frames): an item tooltip's box is a
// native mod's when one draws it (gap_tooltips.rs); else Horizon's own.
fn gap_tooltip_box(
    game: &crate::game::Game<'_>,
    stack: Option<&horizon_client::items::ItemStack>,
    batch: &mut horizon_client::hud::HudBatch,
    x: f32,
    y: f32,
    w: f32,
    h: f32,
) -> std::ops::ControlFlow<()> {
    if crate::game::gap_tooltips::draw(game, stack, batch, [x, y, w, h]) {
        std::ops::ControlFlow::Break(())
    } else {
        std::ops::ControlFlow::Continue(())
    }
}
