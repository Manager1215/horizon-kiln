// What client tooltip and key mods read through Kiln's stand-ins (D-251): Stew Detective a suspicious stew's effects
// (`suspicious_stew_effects` was the saved JSON, a ClassCastException in the tooltip), Nbt Display a stack's components
// written as NBT with the tooltip's registries (null before), Visual Data Size a stack's size in binary NBT
// (`NbtIo.write` to a stream and `Tag.write` were names only), Random Language the game's languages from the
// resources' `pack.mcmeta`. Needs a JDK on PATH and the jars from `sh tools/build-java.sh`:
//
//   sh tools/build-java.sh && cargo test -p horizon-kiln-mod --test tooltip_data -- --ignored --nocapture

use std::path::Path;
use std::process::Command;

#[test]
#[ignore = "needs a JDK and sh tools/build-java.sh"]
fn tooltip_mods_read_stews_nbt_sizes_and_languages() {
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
        // The JVM's own warnings (a busy computer's perf-data file locked by another JVM) on stderr: stdout is
        // what the program printed (D-266).
        .args(["-Xlog:disable", "-Xlog:all=warning:stderr"])
        .arg("-cp")
        .arg(&class_path)
        .arg(repo.join("kiln/tests/TooltipData.java"))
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
            // An effect's duration as saved, 160 ticks when it isn't.
            "stew minecraft:night_vision/100/effect.minecraft.night_vision minecraft:weakness/160/effect.minecraft.weakness",
            // As vanilla writes it: a saved int stays an int (Kiln wrote 7b on 2026-11-21).
            "patch {\"minecraft:custom_name\":\"Kiln\",\"minecraft:repair_cost\":7}",
            // Bytes as vanilla writes them: the whole stack 118 (repair_cost an int, 3 more than a byte), the slotted
            // one's payload 123 (a byte `Slot` more); read back the same, no problems reported.
            "size 118 true 3 123 true ''",
            "languages [ar_sa, en_us, fr_fr] Français (France) true null",
        ]
    );
}
