// Kiln's run before the game (D-305): a mod's language adapter runs before the game reads options.txt (the mod's
// default options become the player's), and the mods' mixins in the game's question methods answer horizon-gaps
// `questions` (gaps/questions); a mod's pack source gives horizon-gaps `packs` its packs; the probes of a mod's VarInt
// and address resolver pass. The test mod (kiln/test-mods/questions) is shaped as YOSBR's adapter, Yeetus
// Experimentus', No Resource Pack Warnings', Global Packs', Krypton's and Fast IP Ping's mixins. Needs a JDK and the
// jars from `sh tools/build-java.sh`.
//
//   sh tools/build-java.sh && cargo test -p horizon-kiln-mod --test gap_answers -- --ignored --nocapture

use std::path::Path;

use horizon_kiln_mod::game::kiln as m;
use horizon_kiln_mod::game::kiln_gaps_run as run;

#[test]
#[ignore = "needs a JDK and sh tools/build-java.sh"]
fn the_run_before_the_game_makes_adapters_and_answers_the_questions() {
    let built = Path::new(env!("CARGO_MANIFEST_DIR")).join("../target/kiln");
    let mod_jar = built.join("test/kiln-test-questions.jar");
    assert!(mod_jar.is_file(), "run sh tools/build-java.sh first");
    let game = std::env::temp_dir().join(format!("kiln-gap-answers-{}", std::process::id()));
    let _ = std::fs::remove_dir_all(&game);
    let kiln = game.join("kiln");
    std::fs::create_dir_all(kiln.join("mods")).unwrap();
    std::fs::create_dir_all(kiln.join("lib")).unwrap();
    std::fs::create_dir_all(kiln.join("config/defaults")).unwrap();
    std::fs::copy(
        built.join("kiln-runtime.jar"),
        kiln.join("kiln-runtime.jar"),
    )
    .unwrap();
    for jar in m::jars(&built.join("lib")) {
        std::fs::copy(&jar, kiln.join("lib").join(jar.file_name().unwrap())).unwrap();
    }
    std::fs::copy(&mod_jar, kiln.join("mods/kiln-test-questions.jar")).unwrap();
    std::fs::write(kiln.join("config/defaults/options.txt"), "fov:0.25\n").unwrap();
    let global = kiln.join("global_packs/required_data/test_pack");
    std::fs::create_dir_all(&global).unwrap();
    std::fs::write(
        global.join("pack.mcmeta"),
        r#"{"pack":{"description":"test"}}"#,
    )
    .unwrap();
    // A folder without pack.mcmeta is no pack.
    std::fs::create_dir_all(kiln.join("global_packs/required_data/notes")).unwrap();
    assert!(run::needs(&kiln.join("mods/kiln-test-questions.jar")));

    let options = game.join("options.txt");
    let answers = run::run(&kiln, &options);
    let log = std::fs::read_to_string(kiln.join(run::LOG)).unwrap_or_default();
    println!("{}:\n{log}", run::LOG);
    let answers = answers.expect("the run wrote no answers");
    let json: serde_json::Value =
        serde_json::from_str(&std::fs::read_to_string(&answers).unwrap()).unwrap();
    for key in ["unstable_world", "experimental_packs", "incompatible_pack"] {
        assert_eq!(
            json[key], false,
            "{key}: the mod's mixin took it away ({json})"
        );
    }
    let packs = json["data_packs"]
        .as_array()
        .expect("the mod's pack source gave its packs");
    assert_eq!(packs.len(), 1, "{json}");
    assert!(
        packs[0]["path"].as_str().unwrap().ends_with("test_pack"),
        "{json}"
    );
    assert_eq!(packs[0]["required"], true, "{json}");
    assert_eq!(json["probes"]["varint"]["agrees"], true, "{json}");
    assert_eq!(
        json["probes"]["address_resolver"]["literal_host_kept"], true,
        "{json}"
    );
    assert_eq!(
        json["probes"]["address_resolver"]["address"], "127.0.0.1/127.0.0.1",
        "{json}"
    );
    for line in run::probe_lines(&json) {
        assert!(line.contains(" works: "), "{line}");
    }
    assert_eq!(
        std::fs::read_to_string(&options).unwrap(),
        "fov:0.25\n",
        "the adapter's options.txt is the player's"
    );
    assert!(!kiln.join("options.txt").exists());
    let _ = std::fs::remove_dir_all(&game);
}
