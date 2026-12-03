// A block changed on the integrated server (D-296): when a player's click just changed it, the game's
// BlockStateBase.useWithoutItem, for the mods' mixins at its return (horizon.rs). Cheap otherwise: one look at the
// click Kiln noted.
fn kiln_block_changed(
    level: &crate::game::GameLevel<'_>,
    dimension: horizon_world::level::Dimension,
    pos: horizon_core::position::BlockPos,
    old: horizon_world::registry::BlockStateId,
    new: horizon_world::registry::BlockStateId,
) {
    crate::game::kiln_horizon::block_changed(level, dimension, pos, old, new);
}
