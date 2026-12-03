// The stand-ins of the census's small families (census 2026-11-27, D-328): packs whose id and location answer each
// other and a folder pack that reads its files (Respackopts, BCLib), ban entries from the ban file's JSON (e4mc),
// FriendlyByteBuf's nullable and optional values by stream codecs (CreativeCore), OptionInstance.IntRange as the game's
// IntRangeBase with xmap (mods' sliders), StringSplitter by a width provider (CreativeCore), DimensionType's storage
// folder (Chunky), the constructors BCLib names, AnvilScreen as an ItemCombinerScreen (BCLib) and the device's
// do-nothing command encoder (CreativeCore).
// Needs a JDK on PATH and the jars from `sh tools/build-java.sh`:
//     sh tools/build-java.sh && cargo test -p horizon-kiln-mod --test server_misc -- --ignored --nocapture

use std::path::Path;
use std::process::Command;

#[test]
#[ignore = "needs a JDK and sh tools/build-java.sh"]
fn server_misc_stand_ins_are_the_games() {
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
        .arg(repo.join("kiln/tests/ServerMisc.java"))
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
            "packs kiln file/demo [demo] true",
            "ban 10.0.0.1 Server true false",
            "buffer 7 null Optional[9]",
            "slider 0.5 9 v5 1.0 Optional.empty",
            "splitter 8.0 ab",
            "folder world/dimensions/demo/moon",
            "members true true true",
            "screens true true",
        ]
    );
}
