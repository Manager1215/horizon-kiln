// A player's move into another level ended, on the integrated server: ServerPlayer.teleport for the Java mods'
// mixins in it (horizon.rs, D-308).
fn kiln_player_changed_dimension(game: &mut crate::game::Game<'_>, player: u128, from: &str, to: &str) {
    use crate::game::kiln as m;
    if game.native_on(m::ID) {
        crate::game::kiln_horizon::changed_dimension(game, player, from, to);
    }
}
