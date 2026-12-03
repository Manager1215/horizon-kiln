// Whether Horizon asks about each experience orb pickup: it does while a mod's mixin is in ExperienceOrb.playerTouch
// (Kiln's Mixin bridge, D-200, D-296); else Horizon gives the orbs as without mods.
fn kiln_experience_orb_pickup_listened(game: &crate::game::Game<'_>, listened: &mut bool) {
    use crate::game::kiln as m;
    if game.native_on(m::ID) && !game.native_window() && m::bridged("experience_orb_pickup") {
        *listened = true;
    }
}
