// Kiln's run before the game (D-305): before Horizon reads options.txt, a short Java of Kiln's own, with only the mods
// that need it, makes their language adapters (a modpack's defaults copied into place: YOSBR, Config Manager) and runs
// the game's methods whose questions Horizon asks in Rust (horizon-gaps `questions`), with those mods' mixins in them;
// what they did becomes the module's answers. Nothing runs when no mod needs it.

use std::io::Read;
use std::path::{Path, PathBuf};
use std::time::{Duration, Instant};

/// The answers' file in Kiln's folder.
pub const ANSWERS: &str = "gap-answers.json";

/// The log of the run's Java, in Kiln's folder.
pub const LOG: &str = "java-gaps.log";

/// The game's classes the run asks (the questions, the mods' data packs, the probes): a mod whose mixin goes into one
/// of them is worth the run.
pub const TARGETS: [&str; 9] = [
    "net/minecraft/client/gui/screens/worldselection/WorldOpenFlows",
    "net/minecraft/client/gui/screens/worldselection/CreateWorldScreen",
    "net/minecraft/client/gui/screens/packs/TransferableSelectionList$PackEntry",
    "net/minecraft/server/packs/repository/PackCompatibility",
    // Global Packs: a world's repository and its sources (horizon-gaps `packs`).
    "net/minecraft/server/packs/repository/PackRepository",
    "net/minecraft/server/packs/repository/ServerPacksSource",
    // Krypton's and Fast IP Ping's probes.
    "net/minecraft/network/VarInt",
    "net/minecraft/network/Utf8String",
    "net/minecraft/client/multiplayer/resolver/ServerAddressResolver",
];

/// How long the game waits for the run at most: a JVM's start and a few classes.
const WAIT: Duration = Duration::from_secs(60);

/// Whether a mod's jar needs the run: its fabric.mod.json names language adapters, or one of its mixin classes (a class
/// file under a path with `mixin` in it) names one of the [`TARGETS`].
pub fn needs(jar: &Path) -> bool {
    let Ok(file) = std::fs::File::open(jar) else {
        return false;
    };
    let Ok(mut zip) = zip::ZipArchive::new(file) else {
        return false;
    };
    for i in 0..zip.len() {
        let Ok(mut entry) = zip.by_index(i) else {
            continue;
        };
        let Ok(name) = entry.name().map(|n| n.into_owned()) else {
            continue;
        };
        let wanted = name == "fabric.mod.json"
            || (name.ends_with(".class") && name.to_ascii_lowercase().contains("mixin"));
        if !wanted {
            continue;
        }
        let mut bytes = Vec::new();
        if entry.read_to_end(&mut bytes).is_err() {
            continue;
        }
        if name == "fabric.mod.json" {
            if serde_json::from_slice::<serde_json::Value>(&bytes)
                .ok()
                .and_then(|v| v.get("languageAdapters").cloned())
                .is_some_and(|a| a.as_object().is_some_and(|a| !a.is_empty()))
            {
                return true;
            }
        } else if TARGETS
            .iter()
            .any(|t| bytes.windows(t.len()).any(|w| w == t.as_bytes()))
        {
            return true;
        }
    }
    false
}

/// The run's class path: Kiln's runtime, the game's libraries, the mods that need it (their nested jars too).
pub fn class_path(kiln: &Path) -> Option<Vec<PathBuf>> {
    use crate::game::kiln as m;
    let wanted: Vec<PathBuf> = m::mod_jars(kiln).into_iter().filter(|j| needs(j)).collect();
    if wanted.is_empty() {
        return None;
    }
    let mut class_path = vec![kiln.join("kiln-runtime.jar")];
    class_path.extend(m::jars(&kiln.join("lib")));
    class_path.extend(m::with_nested(&wanted, kiln));
    Some(class_path)
}

/// The run, once a game, from Kiln's folder `kiln`: the file of answers for horizon-gaps `questions` when the run wrote
/// it (pre_launch.rs sets them), and an `options.txt` a mod wrote in Kiln's folder (the mods' game folder) moved to
/// `options` when the player has none yet.
pub fn run(kiln: &Path, options: &Path) -> Option<PathBuf> {
    use std::sync::atomic::{AtomicBool, Ordering};
    static RAN: AtomicBool = AtomicBool::new(false);
    if RAN.swap(true, Ordering::SeqCst) || !kiln.join("kiln-runtime.jar").is_file() {
        return None;
    }
    let class_path = class_path(kiln)?;
    let started = Instant::now();
    let answers = kiln.join(ANSWERS);
    let _ = std::fs::remove_file(&answers);
    let written = kiln.join("options.txt");
    let had_options = written.exists();
    let user_home = std::env::var_os("HOME").map(PathBuf::from);
    let env = |key: &str| std::env::var(key).ok();
    let home = match crate::game::kiln::find_java(None, &env, user_home.as_deref(), 0) {
        Ok(home) => home,
        Err(_) => {
            log::warn!("Kiln: no Java for the run before the game (D-305)");
            return None;
        }
    };
    let mut java =
        match crate::game::kiln_jvm::JavaHost::start_separate(&home, &class_path, kiln, LOG) {
            Ok(java) => java,
            Err(why) => {
                log::warn!("Kiln: the run before the game didn't start: {why}");
                return None;
            }
        };
    let target = std::path::absolute(&answers).unwrap_or_else(|_| answers.clone());
    let target = target.to_string_lossy().into_owned();
    if let Err(why) = java.send("gaps", &[target.as_str()]) {
        log::warn!("Kiln: the run before the game: {why}");
        return None;
    }
    while !answers.exists() && started.elapsed() < WAIT {
        std::thread::sleep(Duration::from_millis(20));
    }
    // Dropping it stops its process.
    drop(java);
    if !had_options {
        move_options(&written, options);
    }
    log::info!(
        "Kiln: the run before the game took {} ms",
        started.elapsed().as_millis()
    );
    if !answers.exists() {
        log::warn!("Kiln: the run before the game gave no answers in {WAIT:?} ({LOG})");
        return None;
    }
    Some(answers)
}

/// An `options.txt` the mods wrote in their game folder (Kiln's) goes where Horizon reads it, when the player has none
/// there: a modpack's default options (YOSBR). An empty one, or one where the player has theirs, is left out.
pub fn move_options(written: &Path, options: &Path) -> bool {
    let full = std::fs::metadata(written).is_ok_and(|m| m.len() > 0);
    let moved = full && !options.exists() && std::fs::copy(written, options).is_ok();
    if moved {
        log::info!(
            "Kiln: the mods' default options.txt is the player's ({})",
            options.display()
        );
    }
    let _ = std::fs::remove_file(written);
    moved
}

/// The probes' lines for the log: each probe of the answers (`probes`: Krypton's `varint`, Fast IP Ping's
/// `address_resolver`), with whether it passed (`agrees`, `literal_host_kept`).
pub fn probe_lines(answers: &serde_json::Value) -> Vec<String> {
    let Some(probes) = answers.get("probes").and_then(serde_json::Value::as_object) else {
        return Vec::new();
    };
    probes
        .iter()
        .map(|(name, probe)| {
            let passed = ["agrees", "literal_host_kept"]
                .iter()
                .find_map(|k| probe.get(*k).and_then(serde_json::Value::as_bool));
            let verdict = match passed {
                Some(true) => "works",
                Some(false) => "FAILS",
                None => "says nothing",
            };
            format!("Kiln: probe {name} {verdict}: {probe}")
        })
        .collect()
}

/// A jar's mod id (its fabric.mod.json's `id`).
pub fn mod_id(jar: &Path) -> Option<String> {
    let file = std::fs::File::open(jar).ok()?;
    let mut zip = zip::ZipArchive::new(file).ok()?;
    let mut entry = zip.by_name("fabric.mod.json").ok()?;
    let mut bytes = Vec::new();
    entry.read_to_end(&mut bytes).ok()?;
    let json: serde_json::Value = serde_json::from_slice(&bytes).ok()?;
    json.get("id")?.as_str().map(str::to_owned)
}

/// Better Compatibility Checker's status (its `betterStatus`: the modpack's `name`, `version`, and `isMetaData`), as
/// its init reads it, when the mod is among Kiln's: from `metadata.json` (the modpack's, in Kiln's folder, the mods'
/// game folder, or its `config`) when its config says `useMetadata` and the file is there, else from its config's
/// `modpackName` and `modpackVersion` (`config/bcc-common.json`), `CHANGE_ME` as the mod's default. Horizon-gaps
/// `status` carries it in the LAN world's status and compares it in the server list (D-305).
pub fn bcc_status(kiln: &Path) -> Option<serde_json::Value> {
    use crate::game::kiln as m;
    if !m::mod_jars(kiln)
        .iter()
        .any(|jar| mod_id(jar).as_deref() == Some("bcc"))
    {
        return None;
    }
    Some(bcc_status_from(kiln))
}

/// [`bcc_status`] from Kiln's folder's files, the mod's presence aside.
pub fn bcc_status_from(kiln: &Path) -> serde_json::Value {
    use serde_json::{Value, json};
    let read = |p: PathBuf| -> Option<Value> {
        serde_json::from_str(&std::fs::read_to_string(p).ok()?).ok()
    };
    let config = read(kiln.join("config/bcc-common.json")).unwrap_or(Value::Null);
    // Each entry is `{"value": ..., "comments": [...]}`.
    let entry = |key: &str| config.get(key).and_then(|e| e.get("value"));
    let text = |key: &str| {
        entry(key)
            .and_then(Value::as_str)
            .unwrap_or("CHANGE_ME")
            .to_owned()
    };
    let use_metadata = entry("useMetadata").and_then(Value::as_bool) == Some(true);
    if use_metadata {
        let metadata =
            read(kiln.join("metadata.json")).or_else(|| read(kiln.join("config/metadata.json")));
        if let Some(metadata) = metadata {
            let name = metadata.get("name").and_then(Value::as_str);
            let version = metadata
                .get("version")
                .and_then(|v| v.get("name").and_then(Value::as_str).or_else(|| v.as_str()));
            if let (Some(name), Some(version)) = (name, version) {
                return json!({ "name": name, "version": version, "isMetaData": true });
            }
        }
    }
    json!({
        "name": text("modpackName"),
        "version": text("modpackVersion"),
        "isMetaData": false,
    })
}

#[cfg(test)]
mod tests {
    use super::*;
    use std::io::Write;

    fn scratch(name: &str) -> PathBuf {
        let dir = std::env::temp_dir().join(format!("kiln-gaps-run-{name}-{}", std::process::id()));
        let _ = std::fs::remove_dir_all(&dir);
        std::fs::create_dir_all(&dir).unwrap();
        dir
    }

    fn jar(path: &Path, entries: &[(&str, &[u8])]) {
        let mut zip = zip::ZipWriter::new(std::fs::File::create(path).unwrap());
        for (name, bytes) in entries {
            zip.start_file(*name, zip::write::SimpleFileOptions::default())
                .unwrap();
            zip.write_all(bytes).unwrap();
        }
        zip.finish().unwrap();
    }

    #[test]
    fn a_mod_needs_the_run_for_a_language_adapter_or_a_mixin_into_a_question() {
        let dir = scratch("needs");
        let adapter = dir.join("adapter.jar");
        jar(
            &adapter,
            &[(
                "fabric.mod.json",
                br#"{"id":"yosbr","languageAdapters":{"fake":"a.B"}}"#,
            )],
        );
        let mixin = dir.join("mixin.jar");
        jar(
            &mixin,
            &[
                ("fabric.mod.json", br#"{"id":"yeetus"}"#),
                (
                    "com/x/mixin/WorldOpenFlowsMixin.class",
                    b"\xca\xfe..net/minecraft/client/gui/screens/worldselection/WorldOpenFlows..",
                ),
            ],
        );
        let neither = dir.join("neither.jar");
        jar(
            &neither,
            &[
                (
                    "fabric.mod.json",
                    br#"{"id":"other","languageAdapters":{}}"#,
                ),
                // A class outside its mixins that names a target: not a mixin into it.
                (
                    "com/x/Screens.class",
                    b"net/minecraft/client/gui/screens/worldselection/WorldOpenFlows",
                ),
                (
                    "com/x/mixin/TitleMixin.class",
                    b"net/minecraft/client/gui/screens/TitleScreen",
                ),
            ],
        );
        assert!(needs(&adapter));
        assert!(needs(&mixin));
        assert!(!needs(&neither));
        assert!(!needs(&dir.join("missing.jar")));
        let _ = std::fs::remove_dir_all(dir);
    }

    #[test]
    fn the_mods_options_become_the_players_only_when_they_have_none() {
        let dir = scratch("options");
        let written = dir.join("kiln-options.txt");
        let options = dir.join("options.txt");
        std::fs::write(&written, "fov:0.5\n").unwrap();
        assert!(move_options(&written, &options));
        assert_eq!(std::fs::read_to_string(&options).unwrap(), "fov:0.5\n");
        assert!(!written.exists());
        // The player's own stays.
        std::fs::write(&written, "fov:1.0\n").unwrap();
        assert!(!move_options(&written, &options));
        assert_eq!(std::fs::read_to_string(&options).unwrap(), "fov:0.5\n");
        // An empty file (a mod's placeholder) is never the player's.
        std::fs::remove_file(&options).unwrap();
        std::fs::write(&written, "").unwrap();
        assert!(!move_options(&written, &options));
        assert!(!options.exists());
        let _ = std::fs::remove_dir_all(dir);
    }

    #[test]
    fn mods_with_a_mixin_into_a_pack_source_or_a_probed_class_need_the_run() {
        let dir = scratch("needs-more");
        for (name, target) in [
            (
                "globalpacks",
                "net/minecraft/server/packs/repository/PackRepository",
            ),
            ("krypton", "net/minecraft/network/VarInt"),
            (
                "fastipping",
                "net/minecraft/client/multiplayer/resolver/ServerAddressResolver",
            ),
        ] {
            let path = dir.join(format!("{name}.jar"));
            let class = format!("\u{ca}\u{fe}..{target}..");
            jar(
                &path,
                &[
                    (
                        "fabric.mod.json",
                        format!(r#"{{"id":"{name}"}}"#).as_bytes(),
                    ),
                    ("a/mixin/AMixin.class", class.as_bytes()),
                ],
            );
            assert!(needs(&path), "{name}");
            assert_eq!(mod_id(&path).as_deref(), Some(name));
        }
        assert_eq!(mod_id(&dir.join("missing.jar")), None);
        let _ = std::fs::remove_dir_all(dir);
    }

    #[test]
    fn the_probes_say_whether_they_passed() {
        let answers = serde_json::json!({
            "unstable_world": false,
            "probes": {
                "varint": { "mixins": ["krypton's VarIntMixin (overwrite)"], "checked": 20, "agrees": true },
                "address_resolver": { "address": "/127.0.0.1", "literal_host_kept": false },
            }
        });
        let lines = probe_lines(&answers);
        assert_eq!(lines.len(), 2);
        assert!(
            lines
                .iter()
                .any(|l| l.starts_with("Kiln: probe varint works"))
        );
        assert!(
            lines
                .iter()
                .any(|l| l.starts_with("Kiln: probe address_resolver FAILS"))
        );
        assert!(probe_lines(&serde_json::json!({})).is_empty());
    }

    #[test]
    fn better_compatibility_checkers_status_is_read_as_its_init_reads_it() {
        let dir = scratch("bcc");
        // No config yet: the mod's defaults.
        assert_eq!(
            bcc_status_from(&dir),
            serde_json::json!({ "name": "CHANGE_ME", "version": "CHANGE_ME", "isMetaData": false })
        );
        std::fs::create_dir_all(dir.join("config")).unwrap();
        std::fs::write(
            dir.join("config/bcc-common.json"),
            r#"{"modpackName":{"value":"My Pack","comments":["The name"]},
                "modpackVersion":{"value":"2.1","comments":[]},
                "useMetadata":{"value":false,"comments":[]}}"#,
        )
        .unwrap();
        std::fs::write(
            dir.join("metadata.json"),
            r#"{"name":"From Meta","version":{"name":"9"}}"#,
        )
        .unwrap();
        assert_eq!(
            bcc_status_from(&dir),
            serde_json::json!({ "name": "My Pack", "version": "2.1", "isMetaData": false }),
            "metadata.json only when the config says so"
        );
        std::fs::write(
            dir.join("config/bcc-common.json"),
            r#"{"modpackName":{"value":"My Pack"},"modpackVersion":{"value":"2.1"},"useMetadata":{"value":true}}"#,
        )
        .unwrap();
        assert_eq!(
            bcc_status_from(&dir),
            serde_json::json!({ "name": "From Meta", "version": "9", "isMetaData": true })
        );
        // No metadata.json: the config's values.
        std::fs::remove_file(dir.join("metadata.json")).unwrap();
        assert_eq!(bcc_status_from(&dir)["name"], "My Pack");
        // The mod isn't among Kiln's: nothing.
        assert_eq!(bcc_status(&dir), None);
        let _ = std::fs::remove_dir_all(dir);
    }
}
