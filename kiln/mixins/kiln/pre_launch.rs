// The first time Horizon asks where options.txt is (before it reads it, at the game's start): Kiln's run before the
// game (gaps_run.rs, D-305), which may write the player's first options.txt, and whose answers horizon-gaps
// `questions` and `packs` take; its probes go to the log. Then Better Compatibility Checker's status, read from its
// files, for horizon-gaps `status`.
fn kiln_pre_launch() {
    use horizon_client_render::datapack::gap_packs as packs;
    use horizon_client_render::pack_screen::gap_questions as q;
    let kiln = std::path::Path::new("kiln");
    let options = horizon_client::logging::player_dir().join("options.txt");
    if let Some(answers) = crate::game::kiln_gaps_run::run(kiln, &options) {
        let questions = q::read(&answers);
        log::info!("Kiln: the mods answer the game's questions so: {questions:?}");
        q::set(questions);
        let global = packs::read(&answers);
        if !global.is_empty() {
            log::info!("Kiln: the mods' data packs for every world: {global:?}");
        }
        packs::set(global);
        let json = std::fs::read_to_string(&answers)
            .ok()
            .and_then(|s| serde_json::from_str::<serde_json::Value>(&s).ok())
            .unwrap_or_default();
        for line in crate::game::kiln_gaps_run::probe_lines(&json) {
            log::info!("{line}");
        }
    }
    if let Some(status) = crate::game::kiln_gaps_run::bcc_status(kiln) {
        use horizon_client::multiplayer::gap_status as s;
        log::info!("Kiln: Better Compatibility Checker's status: {status}");
        s::set_extra(vec![("betterStatus".to_owned(), status.clone())]);
        s::set_matches(vec![s::Match {
            key: "betterStatus".to_owned(),
            local: status,
            compare: vec!["name".to_owned(), "version".to_owned()],
            same: (
                "bcc.gui.tooltip.compatible_server".to_owned(),
                "§3Server: %s\n§2Client (you): %s".to_owned(),
            ),
            different: (
                "bcc.gui.tooltip.incompatible_server".to_owned(),
                "§6Not the modpack version the server runs\n§4Server: %s\n§4Client (you): %s".to_owned(),
            ),
        }]);
    }
}
