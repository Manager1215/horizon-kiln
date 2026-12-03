// After one of vanilla's HUD layers is drawn: the layer again where the mods' mixins moved what it shows (the mount's
// hearts, the experience bar while riding, D-304), and what the Java mods' code drew inside the game's method for it
// (AppleSkin's food preview in Hud.extractFood), over it, as the game draws it there; Kiln's other HUD ops come before
// Horizon's player bars (D-267).
fn kiln_gui_layer_post(
    game: &crate::game::Game<'_>,
    layer: &str,
    batch: &mut horizon_client::hud::HudBatch,
) {
    use crate::game::kiln as m;
    if !game.native_on(m::ID) || game.ui.hide_gui || game.native_player().is_none() {
        return;
    }
    if game.native_window() && crate::game::kiln_horizon::hud_redrawn(game, layer) {
        crate::game::kiln_horizon::hud_redraw(game, layer, batch);
    }
    let ops = m::hud_ops_after(layer);
    if !ops.is_empty() {
        crate::game::kiln_horizon::draw_ops(game, batch, &ops);
    }
}
