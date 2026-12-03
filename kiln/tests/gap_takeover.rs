// horizon-gaps' `takeover` module's own state (D-335): a screen a mod takes is left closed and asked for once; one the
// mods don't take is the game's. The module is std only, so its source is included here as it is, with its own test.

#[path = "../../gaps/takeover/gap_takeover.rs"]
mod gap_takeover;

#[test]
fn the_module_knows_the_screens_its_hooks_ask_about() {
    assert_eq!(gap_takeover::SCREENS, ["key_binds", "advancements"]);
}
