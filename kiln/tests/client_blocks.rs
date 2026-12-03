// The stand-ins of the census's client-core and block families (census 2026-11-27, D-327): InputConstants.Key's
// digit (Emotecraft), FriendlyByteBuf's static writeNullable (Emotecraft), StateHolder's constructor of the game
// (MaLiLib, ScalableLux), GuiGraphicsExtractor's constructor with a pose (MaLiLib), LevelChunk's constructor from saved
// data (Bobby), BrushableBlockEntity's fields and the loot builders' conditions (Better Archeology).
// Needs a JDK on PATH and the jars from `sh tools/build-java.sh`:
//     sh tools/build-java.sh && cargo test -p horizon-kiln-mod --test client_blocks -- --ignored --nocapture

use std::path::Path;
use std::process::Command;

#[test]
#[ignore = "needs a JDK and sh tools/build-java.sh"]
fn client_and_block_stand_ins_are_the_games() {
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
        .arg(repo.join("kiln/tests/ClientBlocks.java"))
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
            "digits OptionalInt[7] OptionalInt[3] OptionalInt.empty",
            "nullable true 7 false 0",
            "state {lit=true}",
            "constructors true true",
            "fields true true",
        ]
    );
}
