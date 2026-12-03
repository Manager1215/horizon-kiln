// The stand-ins of the census's "rendering core" mods, first 20 by rank (census 2026-11-27, D-325): the game's
// GuiGraphicsExtractor constructor with a pose (MaLiLib, Litematica) and what the generator makes for the family's
// mods, for loading only. Needs a JDK on PATH and the jars from `sh tools/build-java.sh`:
//     sh tools/build-java.sh && cargo test -p horizon-kiln-mod --test render_core_a -- --ignored --nocapture

use std::path::Path;
use std::process::Command;

#[test]
#[ignore = "needs a JDK and sh tools/build-java.sh"]
fn render_core_stand_ins_are_the_games() {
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
    let out = Command::new("java")
        .arg("-cp")
        .arg(&class_path)
        .arg(repo.join("kiln/tests/RenderCoreA.java"))
        .output()
        .expect("java on PATH: a JDK, as tools/build-java.sh needs");
    assert!(
        out.status.success(),
        "{}",
        String::from_utf8_lossy(&out.stderr)
    );
    let out = String::from_utf8_lossy(&out.stdout);
    println!("{out}");
    let lines: Vec<&str> = out.lines().collect();
    assert_eq!(
        lines,
        [
            "extractor true",
            "loading true true true true true",
            "hurt true true",
            "ids minecraft:main minecraft:container/slot/helmet fabric:content"
        ]
    );
}
