// A living entity's health ran out on the integrated server (NeoForge's LivingDeathEvent): Fabric's ALLOW_DEATH, where
// a listener that says no keeps it alive at 1 health (Kiln's Mixin bridge, D-359; horizon.rs).
fn kiln_living_death(
    game: &mut crate::game::Game<'_>,
    entity: u32,
    kind: &str,
    damage_type: &str,
    attacker: u32,
    cancel: &mut bool,
) {
    use crate::game::kiln as m;
    if game.native_on(m::ID) && !game.native_window() {
        crate::game::kiln_horizon::living_death(game, entity, kind, damage_type, attacker, cancel);
    }
}
