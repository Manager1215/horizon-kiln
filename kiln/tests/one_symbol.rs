// The stand-ins of the top-300 mods that started but missed one of the game's symbols (census 2026-11-27, D-318):
// Fabric's PermissionContextOwner on entities and command sources, falling back to the operator level (Simple Voice
// Chat); BlockState's and ChunkAccess's public constructors (Xaero's World Map, Sound Physics Remastered);
// FabricBlockState.getAppearance (Presence Footsteps); NativeImage.getPixels (Dynamic Crosshair); Compostable by a
// context_int_provider (GlitchCore); and the typed client members and generated rendering members of the rest.
// Needs a JDK on PATH and the jars from `sh tools/build-java.sh`:
//     sh tools/build-java.sh && cargo test -p horizon-kiln-mod --test one_symbol -- --ignored --nocapture

use std::path::Path;
use std::process::Command;

#[test]
#[ignore = "needs a JDK and sh tools/build-java.sh"]
fn one_symbol_stand_ins_are_the_games() {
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
        .arg(repo.join("kiln/tests/OneSymbol.java"))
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
            "permission true false true owners true true",
            "block state true true",
            "chunk true",
            "pixels ffff0000 ff0000ff 2",
            "compostable true",
            "client true true true",
            "rendering true true true true true",
        ]
    );
}
