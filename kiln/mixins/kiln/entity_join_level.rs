// An entity joins a server level on the integrated server: the game's ServerLevel.addFreshEntity, for the mods' mixins
// in it (Kiln's Mixin bridge, D-243): one that cancels it at its head keeps the entity out (horizon.rs).
fn kiln_entity_join_level(
    game: &mut crate::game::Game<'_>,
    dimension: &str,
    entity: u32,
    kind: &str,
    pos: [f64; 3],
    loaded_from_disk: bool,
    canceled: &mut bool,
) {
    use crate::game::kiln as m;
    if game.native_on(m::ID) && !game.native_window() {
        crate::game::kiln_horizon::entity_join_level(game, dimension, entity, kind, pos, loaded_from_disk, canceled);
    }
}
