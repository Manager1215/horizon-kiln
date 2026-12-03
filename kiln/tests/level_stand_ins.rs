// The Level-family stand-ins of D-317: a mod's fluid declares its states' properties and its states are values of
// them, as the game's state holders (Resourceful Lib, Architectury, Biomes O' Plenty, Dynamic Surroundings), a chunk
// carries attachments (Balm), Fabric's permission checks answer without a permission provider (WorldEdit), and records'
// other constructors and the members the census named are there. Needs a JDK on PATH and the jars from
// `sh tools/build-java.sh`:
//
//   sh tools/build-java.sh && cargo test -p horizon-kiln-mod --test level_stand_ins -- --ignored --nocapture

use std::path::Path;
use std::process::Command;

#[test]
#[ignore = "needs a JDK and sh tools/build-java.sh"]
fn level_stand_ins_answer_as_the_game() {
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
        .arg(repo.join("kiln/tests/LevelStandIns.java"))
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
            "fluid 16 true 3 true true 5 true",
            "water true 8 false false true true",
            "chunk true",
            "permission worldedit:wand null true true false true",
            "records 5..5 7 2",
            "members true",
            "vertex 28 12 4 36 false",
            "tag #minecraft:logs true true",
            "ids true true true",
        ]
    );
}
