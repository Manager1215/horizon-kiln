// The minimap a Java minimap mod shows, by its own settings (Xaero's Minimap, JourneyMap: their corner, size, zoom,
// rotation and shape, read from their configuration in Java each tick), drawn by Horizon's own minimap of the loaded
// chunks (D-338). The mods draw theirs with the game's GPU classes, which Horizon replaces; a minimap another native
// mod set first stands.
fn kiln_minimap(game: &crate::game::Game<'_>, minimap: &mut Option<crate::game::native_hooks::NativeMinimap>) {
    use crate::game::kiln as m;
    use horizon_client::extras::Corner;
    if minimap.is_some() || !game.native_on(m::ID) || !game.native_window() {
        return;
    }
    let Some(asked) = m::minimap_asked() else {
        return;
    };
    let corner = match asked.corner {
        0 => Corner::TopLeft,
        1 => Corner::TopRight,
        2 => Corner::BottomLeft,
        _ => Corner::BottomRight,
    };
    *minimap = Some(crate::game::native_hooks::NativeMinimap {
        corner,
        size: asked.size,
        blocks_per_pixel: asked.blocks_per_pixel,
        rotate: asked.rotate,
        round: asked.round,
    });
}
