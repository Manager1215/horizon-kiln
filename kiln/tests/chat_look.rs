// The chat's stand-ins as the mods' mixins find them (D-307, horizon-gaps `chat`): kiln.ChatLook sees the game's own
// caps, bar and no intro on a chat no mod changed (so nothing goes to Horizon's), a message from Horizon's chat goes
// back only when the mods' code changed it, a mod's line goes to Horizon's chat as before, a player's head is the
// game's JSON (`{"object":"player"}`, which Horizon's text draws), `ChatComponent$1` is the line consumer Chat Heads
// targets, and the sent messages keep the game's 100. Needs a JDK on PATH and the jars from `sh tools/build-java.sh`:
//
//   sh tools/build-java.sh && cargo test -p horizon-kiln-mod --test chat_look -- --ignored --nocapture

use horizon_kiln_mod::game::kiln_jvm::{Reply, parse};
use std::path::Path;
use std::process::Command;

#[test]
#[ignore = "needs a JDK and sh tools/build-java.sh"]
fn the_chat_stand_ins_are_the_games_until_a_mod_changes_them() {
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
        .arg(repo.join("kiln/tests/ChatLookTest.java"))
        .output()
        .expect("java on PATH: a JDK, as tools/build-java.sh needs");
    assert!(
        out.status.success(),
        "{}",
        String::from_utf8_lossy(&out.stderr)
    );
    let stdout = String::from_utf8_lossy(&out.stdout);
    println!("{stdout}");
    let checks: Vec<&str> = stdout
        .lines()
        .filter_map(|l| l.strip_prefix("kiln-test "))
        .collect();
    for expected in [
        "look chat_history [100 100]",
        "look chat_indicator [-]",
        "look chat_intro []",
        "look chat_recent [100]",
        "lines 2 a mod's line / from the game",
        "kept 100 100",
        "first true",
        "recent 100 sent 150 sent 249",
    ] {
        assert!(
            checks.contains(&expected),
            "{expected:?} not in {checks:#?}"
        );
    }
    let head = checks
        .iter()
        .find_map(|l| l.strip_prefix("head "))
        .expect("the head's JSON");
    let head: serde_json::Value = serde_json::from_str(head).unwrap();
    assert_eq!(
        head,
        serde_json::json!({"object": "player", "player": {"name": "Steve"}, "hat": true})
    );
    // The replies: the mod's lines only (the received message wasn't changed, the look sends nothing by itself).
    let replies: Vec<Reply> = stdout
        .lines()
        .filter(|l| !l.starts_with("kiln-test "))
        .map(parse)
        .collect();
    assert!(
        matches!(replies.first(), Some(Reply::Chat(line)) if line == "a mod's line"),
        "{replies:#?}"
    );
    assert_eq!(replies.len(), 121, "the mod's 121 lines, nothing else");
}
