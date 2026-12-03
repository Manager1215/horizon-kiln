// The first-person hands' tick: while the player paddles a boat Horizon drops both hands, as vanilla; a hand the Java
// mods' mixins in FirstPersonHandsAndItems.tick keep up (Boat Item View, D-304) shows the held item and stays up, as
// their mixin does it: the shown item set to the held one, the height raised so the tick's drop leaves it at the top.
fn kiln_tick_hand(game: &mut crate::game::Game<'_>) {
    use crate::game::kiln as m;
    if !game.native_on(m::ID) || !game.native_window() || !game.hands_busy() {
        return;
    }
    let [main, off] = m::hands_shown_rowing();
    if main {
        game.visible_hands[0] = (game.selected, game.inventory[game.selected].clone());
        game.hands_replaced[0] = false;
        game.heights.main = 1.4;
    }
    if off {
        // The off hand's slot, as Horizon numbers it (`usize::MAX`).
        game.visible_hands[1] = (usize::MAX, game.offhand.clone());
        game.hands_replaced[1] = false;
        game.heights.off = 1.4;
    }
}
