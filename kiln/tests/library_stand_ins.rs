// Library mods that didn't start (D-235) and mods whose start named a game class or member Kiln lacked (D-265): what
// Bookshelf, Puzzles Lib, Open Parties and Claims, The Lost Cities, Farmer's Delight, Coolrain, Crawl and Beautify need
// of Kiln's stand-ins. The test mod's entrypoint fails unless each links and behaves as the game's
// (kiln/test-mods/libraries): a loot entry's codec from `uniformFields`, named on the mod's own class as javac names an
// inherited static; a mod's own `Holder.Reference`; Fabric API's `ExtractItemDecorationsCallback` and
// `HudStatusBarHeightRegistry`; the server's `TickTask`; and, when KILN_RESOURCES names the game's prepared resources,
// the vine's `west` property. Needs a JDK and the jars from `sh tools/build-java.sh`.
//
//   sh tools/build-java.sh && KILN_RESOURCES=~/horizon-resources/26.3 \
//     cargo test -p horizon-kiln-mod --test library_stand_ins -- --ignored --nocapture

use std::path::Path;
use std::time::{Duration, Instant};

use horizon_kiln_mod::game::kiln as m;

#[test]
#[ignore = "needs a JDK and sh tools/build-java.sh"]
fn library_mods_find_the_stand_ins_they_need() {
    let built = Path::new(env!("CARGO_MANIFEST_DIR")).join("../target/kiln");
    let mod_jar = built.join("test/kiln-test-libraries.jar");
    assert!(mod_jar.is_file(), "run sh tools/build-java.sh first");
    // The game's prepared resources, when KILN_RESOURCES names them: the vine's check runs only then.
    let resources = std::env::var_os("KILN_RESOURCES");
    if let Some(resources) = &resources {
        horizon_kiln_mod::game::kiln_jvm::set_resources(Path::new(resources));
    }
    let game = std::env::temp_dir().join(format!("kiln-libraries-{}", std::process::id()));
    let _ = std::fs::remove_dir_all(&game);
    let kiln = game.join("kiln");
    std::fs::create_dir_all(kiln.join("mods")).unwrap();
    std::fs::create_dir_all(kiln.join("lib")).unwrap();
    std::fs::copy(
        built.join("kiln-runtime.jar"),
        kiln.join("kiln-runtime.jar"),
    )
    .unwrap();
    for jar in m::jars(&built.join("lib")) {
        std::fs::copy(&jar, kiln.join("lib").join(jar.file_name().unwrap())).unwrap();
    }
    std::fs::copy(&mod_jar, kiln.join("mods/kiln-test-libraries.jar")).unwrap();
    let data = game.join("horizon-mods/.horizon-mod-data/kiln");
    std::fs::create_dir_all(&data).unwrap();

    let snapshot = m::Snapshot {
        connected: true,
        in_world: true,
        game_time: 10,
        dimension: "minecraft:overworld".into(),
        ..m::Snapshot::default()
    };
    let mut chat: Vec<String> = m::tick(&data, || None, || vec![6; 128], snapshot.clone());
    let deadline = Instant::now() + Duration::from_secs(30);
    while !chat.iter().any(|l| l.contains("Java mods running")) {
        assert!(
            Instant::now() < deadline,
            "the mod's entrypoint never answered: {chat:?}"
        );
        chat.extend(m::tick(&data, || None, || vec![6; 128], snapshot.clone()));
        std::thread::sleep(m::TICK);
    }
    println!("chat: {chat:#?}");
    if resources.is_none() {
        println!("KILN_RESOURCES names no resources: the vine's properties weren't checked");
    }
    assert!(
        !chat
            .iter()
            .any(|l| l.contains("Kiln Test Libraries didn't start")),
        "a library stand-in is missing or wrong: {chat:?}"
    );
    assert!(
        chat.iter()
            .any(|l| l.starts_with("Kiln: 1 of 1 Java mods running on Java ")),
        "{chat:?}"
    );
    let _ = std::fs::remove_dir_all(&game);
}
