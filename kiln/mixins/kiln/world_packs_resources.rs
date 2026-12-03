// Before Horizon reads a world's data packs, where the function knows the game's prepared resources: Kiln's Java
// started from here (loot.rs's, before the window's first tick) hears where they are, as the game's Java does
// (D-235: The Lost Cities' main entrypoint reads the game's vine's properties, kiln.GameStates' from the resources);
// then the Java mods' world generation and loot changes, as world_packs.rs.
fn kiln_world_packs_known(resources: &std::path::Path) {
    crate::game::kiln_jvm::set_resources(resources);
    let kiln = std::path::Path::new("kiln");
    crate::game::kiln_structures::prepare(kiln);
    crate::game::kiln_loot::prepare(kiln);
}
