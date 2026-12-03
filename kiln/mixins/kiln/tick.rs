// Each game tick. In the window's game, in a world: Kiln starts on the first one, then gives its Java mods a
// client tick with the game's state. In the single-player server's game: it publishes the player's
// advancements for the window's (horizon.rs says why), and does what Java mods' block code did from hooks that
// couldn't (a neighbour change, a placement).
fn kiln_tick(game: &mut crate::game::Game<'_>) {
    use crate::game::{kiln as m, kiln_horizon as h};
    if !game.native_on(m::ID) {
        return;
    }
    if !game.native_window() {
        h::publish_server_advancements(game);
        h::apply_pending(game);
        return;
    }
    if game.native_player().is_none() {
        return;
    }
    let data_dir = game.native_data_dir(m::ID);
    // D-340: whether this game's Horizon is the commit Kiln was tested on (logged once; chat and overlay say it).
    m::set_horizon_build(h::horizon_build);
    crate::game::kiln_jvm::set_resources(&game.options.resources);
    // D-112: the game's Java starts with its crash window.
    m::set_crash_watch(true);
    // D-180: the game's baby sizes, which Java's entities of a game type take when loaded as babies.
    m::set_babies(h::babies_field);
    // The game's effects' colours (Status Effect Bars' bars take them, D-291).
    m::set_effect_colors(h::effect_colors_field);
    let snapshot = h::snapshot(game);
    let lines = m::tick(
        &data_dir,
        || game.native_setting(m::ID, "java_home"),
        || h::font_widths(game),
        snapshot,
    );
    let before = h::chat_count(game);
    for line in lines {
        game.native_chat(&line);
    }
    for component in m::take_chat_components() {
        h::chat_component(game, component);
    }
    h::chat_written(game, before);
    // What the mods changed of the game's state Horizon owns (D-105).
    h::apply_back(game);
    h::show_mod_keys(game);
    h::play(game, m::take_played());
    // What the mods sent as the player (ClientPacketListener.sendCommand): the mods' client commands take it first,
    // as Fabric's do, then the server, or the game's own commands without one.
    for (attended, command) in m::take_sent() {
        if game.client_mod_command(&command) {
            continue;
        }
        if game.remote.is_some() {
            if attended {
                game.send_command(&command);
            } else {
                game.send_unattended_command(&command);
            }
        } else {
            game.run_command(&command);
        }
    }
    // What the mods sent as chat (ClientPacketListener.sendChat): on a server (single player's own included) as the
    // player typed it, which the server answers with the chat line (or the command's own answer); without one, a
    // slash is the game's own or a mod's command, and the rest is the player's line in their chat.
    for message in m::take_sent_chat() {
        if game.remote.is_some() {
            game.send_chat(&message);
        } else if let Some(command) = message.strip_prefix('/') {
            if !game.client_mod_command(command) {
                game.run_command(command);
            }
        } else {
            game.handle_chat_input(&message);
        }
    }
    // Stacks the mods threw out of the open menu's slots (MultiPlayerGameMode.handleContainerInput, THROW): the game
    // throws them as it does when the player presses the drop key over a slot.
    for (slot, button) in m::take_thrown() {
        h::throw_slot(game, slot, button);
    }
    // The mods' payloads for the server, over Horizon's channel for mods: in single player too, where the window joins
    // its own server through memory.
    for data in m::take_net() {
        if let Err(why) = game.native_net_send_to_server(m::NET_CHANNEL, &data) {
            log::warn!("Kiln: a mod's payload for the server wasn't sent: {why}");
        }
    }
}
