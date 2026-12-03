// The stand-ins Presence Footsteps' step generator reads (D-334): a block's vanilla default shapes, the box's axis
// bounds and moves, and a crash report's exception as its ReportedException's cause.
// Needs a JDK on PATH and the jars from `sh tools/build-java.sh`:
//     sh tools/build-java.sh && cargo test -p horizon-kiln-mod --test sound_stand_ins -- --ignored --nocapture

use std::path::Path;
use std::process::Command;

#[test]
#[ignore = "needs a JDK and sh tools/build-java.sh"]
fn sound_stand_ins_are_the_games() {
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
        .arg(repo.join("kiln/tests/SoundStandIns.java"))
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
            "shapes AABB[0.0, 0.0, 0.0] -> [1.0, 1.0, 1.0] true false true",
            "box 1.0 5.0 1.0 true false AABB[-1.0, 1.0, 2.0] -> [3.0, 4.0, 7.0] 3.0",
            "cause true Generating PF sounds",
        ]
    );
}
