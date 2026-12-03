// The widgets the config libraries build their screens from (Cloth Config, YACL, MidnightLib, JamLib, ukulib; D-274):
// a tab bar choosing between tabs of widgets, text wrapped to a width, a button with a sprite, a text cut to its width.
// kiln/tests/ConfigWidgets.java drives them through Kiln's own input and drawing (kiln.Screens) and checks each step.
// Needs a JDK on PATH and the jars from `sh tools/build-java.sh`:
//
//   sh tools/build-java.sh && cargo test -p horizon-kiln-mod --test config_widgets -- --ignored --nocapture

use std::path::Path;
use std::process::Command;

#[test]
#[ignore = "needs a JDK and sh tools/build-java.sh"]
fn tabs_wrapped_text_sprite_buttons_and_cut_labels_work_on_a_mods_screen() {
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
        .args(["-Xlog:disable", "-Xlog:all=warning:stderr"])
        .arg("-cp")
        .arg(&class_path)
        .arg(repo.join("kiln/tests/ConfigWidgets.java"))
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
        "tabs:",
        "tab click:",
        "selectTab:",
        "multi-line text:",
        "sprite button:",
        "string widget:",
        "all checks passed",
    ] {
        assert!(stdout.contains(step), "no line {step:?} in {stdout}");
    }
}
