// The model layer definitions of D-309: a mod's mesh, parts, poses and boxes are kept and bake into a tree of model
// parts, as the game's (MeshDefinition.getRoot() was null: Wavey Capes stopped on it at start). Needs a JDK on PATH
// and the jars from `sh tools/build-java.sh`:
//
//   sh tools/build-java.sh && cargo test -p horizon-kiln-mod --test model_definitions -- --ignored --nocapture

use std::path::Path;
use std::process::Command;

#[test]
#[ignore = "needs a JDK and sh tools/build-java.sh"]
fn model_layer_definitions_are_data() {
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
        .arg(repo.join("kiln/tests/ModelDefinitions.java"))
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
            "root true child true",
            "baked 2.0 0.5 1 -5.0 16.0 true false",
            "parts 3 lookup true true",
            "pose 0.0,2.0 1.0,0.2 scale 1.0",
            "missing made empty true replaced keeps children true cleared true",
            "set true",
            "uv 0.25 -3.5",
        ]
    );
}
