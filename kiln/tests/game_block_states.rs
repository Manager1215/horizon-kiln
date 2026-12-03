// The game's blocks' states through Kiln's stand-ins, with real Java (D-247): a game's block whose stand-in class
// declares none of its properties (a repeater, a lectern) keeps the game's values from the game's prepared resources,
// so a mod's `setValue(RepeaterBlock.FACING, ...)` works and the state goes to the game whole; and the turns and
// distances Note Block Assistant lays its template out with. The resources here are a small `facts.json` of the
// game's shape, written by the test. Needs a JDK on PATH and the jars from `sh tools/build-java.sh`:
//
//   sh tools/build-java.sh && cargo test -p horizon-kiln-mod --test game_block_states -- --ignored --nocapture

use std::path::Path;
use std::process::Command;

/// `facts.json` as the game's resources have it: each state's values by number, each block's default state's number.
const FACTS: &str = r#"{
  "states": [
    ["minecraft:air", true, false, "Block{minecraft:air}", {"id": "minecraft:air"}],
    ["minecraft:stone", false, false, "Block{minecraft:stone}", {"id": "minecraft:stone"}],
    ["minecraft:repeater", false, false, "x", {"properties": {"powered": "true", "locked": "true", "facing": "north", "delay": "1"}, "id": "minecraft:repeater"}],
    ["minecraft:repeater", false, false, "x", {"properties": {"powered": "false", "locked": "false", "facing": "north", "delay": "1"}, "id": "minecraft:repeater"}],
    ["minecraft:lectern", false, false, "x", {"properties": {"powered": "false", "has_book": "false", "facing": "north"}, "id": "minecraft:lectern"}]
  ],
  "defaults": {"minecraft:air": 0, "minecraft:stone": 1, "minecraft:repeater": 3, "minecraft:lectern": 4}
}"#;

#[test]
#[ignore = "needs a JDK and sh tools/build-java.sh"]
fn a_games_block_keeps_the_games_properties() {
    let repo = Path::new(env!("CARGO_MANIFEST_DIR")).join("..");
    let runtime = repo.join("target/kiln/kiln-runtime.jar");
    assert!(runtime.is_file(), "run sh tools/build-java.sh first");
    let libs = std::fs::read_dir(repo.join("target/kiln/lib"))
        .into_iter()
        .flatten()
        .flatten()
        .map(|e| e.path())
        .filter(|p| p.extension().is_some_and(|e| e == "jar"));
    let class_path = std::env::join_paths(std::iter::once(runtime).chain(libs)).unwrap();
    let resources =
        std::env::temp_dir().join(format!("kiln-game-block-states-{}", std::process::id()));
    std::fs::create_dir_all(&resources).unwrap();
    std::fs::write(resources.join("facts.json"), FACTS).unwrap();
    let mut resources_arg = std::ffi::OsString::from("-Dkiln.resources=");
    resources_arg.push(&resources);
    let out = Command::new("java")
        // The JVM's own warnings (a busy computer's perf-data file locked by another JVM) on stderr: stdout is
        // what the program printed (D-266).
        .args(["-Xlog:disable", "-Xlog:all=warning:stderr"])
        .arg(resources_arg)
        .arg("-cp")
        .arg(&class_path)
        .arg(repo.join("kiln/tests/GameBlockStates.java"))
        .output()
        .expect("java on PATH: a JDK, as tools/build-java.sh needs");
    let _ = std::fs::remove_dir_all(&resources);
    let stdout = String::from_utf8_lossy(&out.stdout);
    println!("{stdout}");
    let log = String::from_utf8_lossy(&out.stderr);
    let failed: Vec<&str> = stdout.lines().filter(|l| l.starts_with("FAILED")).collect();
    assert!(failed.is_empty(), "{}\n{log}", failed.join("\n"));
    assert!(out.status.success(), "{log}");
    let passed = stdout.lines().filter(|l| l.starts_with("ok ")).count();
    assert!(passed >= 30, "{passed} cases passed: {log}");
}
