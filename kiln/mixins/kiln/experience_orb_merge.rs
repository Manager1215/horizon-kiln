// Experience orb `into` takes orb `from` in on the integrated server (D-296): Kiln counts the clump's points when the
// mods' mixins merged orbs of different values, which Horizon would count as orbs of `into`'s value (horizon.rs).
fn kiln_experience_orb_merge(
    game: &mut crate::game::Game<'_>,
    dimension: &str,
    into: u32,
    from: u32,
    from_value: u32,
    canceled: &mut bool,
) {
    use crate::game::kiln as m;
    if game.native_on(m::ID) && !game.native_window() {
        crate::game::kiln_horizon::experience_orb_merge(game, dimension, into, from, from_value, canceled);
    }
}
