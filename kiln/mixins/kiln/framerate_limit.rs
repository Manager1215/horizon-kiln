// The frame rate the window is held to: what the Java mods' mixins make the game's FramerateLimitTracker give, when
// lower (Dynamic FPS's limit while the window is in the background, D-304). Horizon keeps the lower of its own and
// ours. Java says it once a tick in a world only, so out of one the game's own stands.
fn kiln_framerate_limit(game: &crate::game::Game<'_>, limit: &mut i32) {
    use crate::game::kiln as m;
    if game.native_on(m::ID)
        && game.native_window()
        && game.native_player().is_some()
        && let Some(asked) = m::frame_limit()
        && asked < *limit
    {
        *limit = asked;
    }
}
