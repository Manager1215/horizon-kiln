// The picture under an item's tooltip, drawn where Horizon put it in the box (D-304; horizon.rs).
fn kiln_tooltip_component_draw(
    game: &crate::game::Game<'_>,
    stack: &horizon_client::items::ItemStack,
    batch: &mut horizon_client::hud::HudBatch,
    origin: [f32; 2],
) {
    use crate::game::kiln as m;
    if game.native_on(m::ID) && game.native_window() && m::bridged("tooltip") {
        crate::game::kiln_horizon::tooltip_component_draw(game, stack, batch, origin);
    }
}
