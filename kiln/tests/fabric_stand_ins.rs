// The Fabric API stand-ins of D-263: the entry-added event of a registry and the change event of a game rule are
// there (they were null, and five mods threw as they started), `FabricRegistryBuilder.create(key)` makes a mod's own
// registry (TerraBlender, Lithostitched, Terralith, Tectonic), `FabricParticleTypes` makes particle types (three mods
// registered a provider for null), and a method Kiln adds to an interface for a mixin is public (a protected one is
// a ClassFormatError, as in Registry.referenceHolderWithLifecycle). Needs a JDK on PATH and the jars from
// `sh tools/build-java.sh`:
//
//   sh tools/build-java.sh && cargo test -p horizon-kiln-mod --test fabric_stand_ins -- --ignored --nocapture

use std::path::Path;
use std::process::Command;

#[test]
#[ignore = "needs a JDK and sh tools/build-java.sh"]
fn fabric_stand_ins_are_made_not_null() {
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
        .arg(repo.join("kiln/tests/FabricStandIns.java"))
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
            "added [0 test:a x, 1 test:b y] same true",
            "rule true",
            "registry test:made true root true",
            "particle true true test:spark true",
            "interface public / public static final",
        ]
    );
}
