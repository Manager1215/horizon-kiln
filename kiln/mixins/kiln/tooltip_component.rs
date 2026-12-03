// The picture under an item's tooltip, measured: what the Java mods' code makes it (ItemStack.getTooltipImage and the
// part ClientTooltipComponent.create makes for it: ShulkerBoxTooltip's preview), as Java last drew it (D-304;
// horizon.rs). Another mod's answer stands.
fn kiln_tooltip_component(
    game: &crate::game::Game<'_>,
    stack: &horizon_client::items::ItemStack,
    size: &mut Option<[f32; 2]>,
) {
    use crate::game::kiln as m;
    if size.is_none() && game.native_on(m::ID) && game.native_window() && m::bridged("tooltip") {
        crate::game::kiln_horizon::tooltip_component(stack, size);
    }
}
