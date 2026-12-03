// Whether experience orb `into` takes orb `from` in on the integrated server: the game's ExperienceOrb.canMerge, for
// the mods' mixins in it (Kiln's Mixin bridge, D-296): what they answer is Horizon's (horizon.rs).
fn kiln_experience_orb_can_merge(
    game: &mut crate::game::Game<'_>,
    dimension: &str,
    into: u32,
    from: u32,
    into_value: u32,
    from_value: u32,
    can_merge: &mut bool,
) {
    use crate::game::kiln as m;
    if game.native_on(m::ID) && !game.native_window() {
        crate::game::kiln_horizon::experience_orb_can_merge(game, dimension, into, from, into_value, from_value, can_merge);
    }
}
