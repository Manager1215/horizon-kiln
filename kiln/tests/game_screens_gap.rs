// Java's half of horizon-gaps' `screens` module (D-306): the inventory's mirror of the game's recipe book button and
// what Kiln tells the game of it, with the button and once a mod took it away; the text fields' word rule, vanilla's
// in Kiln's own EditBox, and a mod's rule found and turned into the game's table. kiln/tests/GameScreensGap.java does
// it and checks each step. Needs a JDK on PATH and the jars from `sh tools/build-java.sh`:
//
//   sh tools/build-java.sh && cargo test -p horizon-kiln-mod --test game_screens_gap -- --ignored --nocapture

use std::path::Path;
use std::process::Command;

#[test]
#[ignore = "needs a JDK and sh tools/build-java.sh"]
fn the_recipe_book_mirror_and_the_word_rule_reach_the_game() {
    let repo = Path::new(env!("CARGO_MANIFEST_DIR")).join("..");
    let runtime = repo.join("target/kiln/kiln-runtime.jar");
    assert!(runtime.is_file(), "run sh tools/build-java.sh first");
    // The libraries the stand-ins use (JOML for the drawing's pose), as Kiln's Java has them.
    let libs = std::fs::read_dir(repo.join("target/kiln/lib"))
        .into_iter()
        .flatten()
        .flatten()
        .map(|e| e.path())
        .filter(|p| p.extension().is_some_and(|e| e == "jar"));
    let class_path = std::env::join_paths(std::iter::once(runtime).chain(libs)).unwrap();
    let out = Command::new("java")
        // The JVM's own warnings (a busy computer's perf-data file locked by another JVM) on stderr: stdout is
        // what the program printed (D-266).
        .args(["-Xlog:disable", "-Xlog:all=warning:stderr"])
        .arg("-cp")
        .arg(&class_path)
        .arg(repo.join("kiln/tests/GameScreensGap.java"))
        .output()
        .expect("java on PATH: a JDK, as tools/build-java.sh needs");
    let stdout = String::from_utf8_lossy(&out.stdout);
    print!("{stdout}");
    assert!(
        out.status.success(),
        "{}",
        String::from_utf8_lossy(&out.stderr)
    );
    for step in [
        "ok: the inventory has vanilla's recipe book button",
        "ok: hidden by a mod as it is added, the game's goes",
        "ok: without it, the game's goes too",
        "ok: a mod's rule is found",
        "ok: its table for the game",
        "ok: a left click puts the rest back: the wheel moved one",
        "ok: a right click outside throws one",
        "all checks passed",
    ] {
        assert!(stdout.contains(step), "no line {step:?} in {stdout}");
    }
}
