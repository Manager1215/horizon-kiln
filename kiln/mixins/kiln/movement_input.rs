// The walk the Java mods' input makes while a screen is open, when Horizon's has none (D-351): InvMove presses the
// movement keys in the inventory, and vanilla's KeyboardInput in Java turns them into the impulses Horizon takes here.
// Java says it only while one of its screens is open, so while playing Horizon's own input stands.
fn kiln_movement_input(
    game: &crate::game::Game<'_>,
    forward: &mut f32,
    strafe: &mut f32,
    jump: &mut bool,
    sneak: &mut bool,
) {
    use crate::game::kiln as m;
    if game.native_on(m::ID)
        && game.native_window()
        && *forward == 0.0
        && *strafe == 0.0
        && !*jump
        && !*sneak
        && let Some(walk) = m::screen_move()
    {
        *forward = walk.forward;
        *strafe = walk.strafe;
        *jump = walk.jump;
        *sneak = walk.sneak;
    }
}
