// D-340: Kiln says, in one line, when the game isn't the Horizon it was tested on: in the chat once per world, in
// Kiln's log and in the overlay. Here: what it reads of the game (the launcher's folder of a native build, the hook
// points' version), the line, once per world, and that the commit Kiln pins is the same everywhere it is named. No
// Java and no game needed:
//
//   cargo test -p horizon-kiln-mod --test horizon_build

use std::path::Path;

use horizon_kiln_mod::game::kiln as m;

fn repo() -> &'static Path {
    Path::new(env!("CARGO_MANIFEST_DIR")).parent().unwrap()
}

#[test]
fn the_launchers_folder_names_the_commit() {
    let from = |path: &str| m::horizon_from_path(Path::new(path));
    // Horizon's launcher installs a native build in versions/native-<commit's 7>-<12 hex>/.
    assert_eq!(
        from("/home/p/.local/share/horizon/versions/native-0d8411b-1a2b3c4d5e6f/horizon-client"),
        Some("0d8411b".into())
    );
    assert_eq!(
        from("/home/p/.local/share/horizon/versions/native-3FB4C31-1a2b3c4d5e6f/horizon-client"),
        Some("3fb4c31".into())
    );
    // A program inside a folder of the build (an app bundle) still finds it.
    assert_eq!(
        from(
            "/Users/p/Library/Horizon/versions/native-0d8411b-1a2b3c4d5e6f/Horizon.app/Contents/MacOS/horizon-client"
        ),
        Some("0d8411b".into())
    );
    // native.py's build, a build of one's own, a release the launcher downloaded: not known.
    for path in [
        "/home/manager/kiln-runs/horizon-mods-pool1/native/target/cargo/fast/horizon-client",
        "/home/p/.local/share/horizon/versions/nightly-2026-11-04-3fb4c31/horizon-client",
        "/home/p/.local/share/horizon/versions/native-0d8411-1a2b3c4d5e6f/horizon-client",
        "/home/p/.local/share/horizon/versions/native-0d8411b-xyz/horizon-client",
        "horizon-client",
    ] {
        assert_eq!(from(path), None, "{path}");
    }
}

#[test]
fn the_horizon_kiln_was_tested_on_says_nothing() {
    assert_eq!(
        m::horizon_warning(Some(m::TESTED_HORIZON), m::TESTED_HOOKS),
        None
    );
    assert_eq!(m::horizon_warning(Some("3fb4c31"), m::TESTED_HOOKS), None);
    assert_eq!(m::horizon_warning(Some("3FB4C31\n"), m::TESTED_HOOKS), None);
    // Not known, with the hook points Kiln was built for (native.py's builds, the PC's proofs): nothing to say.
    assert_eq!(m::horizon_warning(None, m::TESTED_HOOKS), None);
}

#[test]
fn another_horizon_is_named_in_one_line() {
    assert_eq!(
        m::horizon_warning(Some("0d8411b"), 361).as_deref(),
        Some(
            "Kiln was tested on Horizon Nightly 2026-11-04 (3fb4c31); this is Horizon 0d8411b: some mods or fixes may not work."
        )
    );
    // The same hook points, another commit: still another Horizon.
    assert!(
        m::horizon_warning(Some("0d8411b2c3"), m::TESTED_HOOKS)
            .unwrap()
            .contains("this is Horizon 0d8411b:")
    );
    // No commit known, but other hook points: another Horizon all the same.
    assert_eq!(
        m::horizon_warning(None, 361).as_deref(),
        Some(
            "Kiln was tested on Horizon Nightly 2026-11-04 (3fb4c31); this is another Horizon (native hook points v361, Kiln's v359): some mods or fixes may not work."
        )
    );
}

#[test]
fn the_chat_says_it_once_per_world() {
    let world = |level: &str, server: &str| {
        m::world_key(&m::WindowState {
            level: level.into(),
            server: server.into(),
            ..Default::default()
        })
    };
    // Before the game said what it is, nothing.
    assert_eq!(m::horizon_chat_line(&world("New World", "")), None);
    assert_eq!(m::horizon_line(), None);
    m::set_horizon_build(|| (Some("0d8411b".into()), 361));
    // Read once: the game is the same every tick.
    m::set_horizon_build(|| panic!("read again"));
    let line = m::horizon_line().unwrap();
    assert!(line.contains("this is Horizon 0d8411b"), "{line}");
    assert_eq!(
        m::horizon_chat_line(&world("New World", "")),
        Some(line.clone())
    );
    assert_eq!(m::horizon_chat_line(&world("New World", "")), None);
    assert_eq!(
        m::horizon_chat_line(&world("Other", "")),
        Some(line.clone())
    );
    assert_eq!(
        m::horizon_chat_line(&world("", "mc.example.net")),
        Some(line)
    );
    assert_eq!(m::horizon_chat_line(&world("New World", "")), None);
}

#[test]
fn the_tested_horizon_says_nothing_in_any_world() {
    m::set_horizon_build(|| (None, m::TESTED_HOOKS));
    assert_eq!(m::horizon_line(), None);
    assert_eq!(m::horizon_chat_line("New World\n"), None);
}

#[test]
fn the_pinned_horizon_is_the_same_everywhere() {
    let read = |path: &str| std::fs::read_to_string(repo().join(path)).unwrap();
    let compatibility: serde_json::Value =
        serde_json::from_str(&read("kiln/compatibility.json")).unwrap();
    assert_eq!(
        compatibility["horizon_revision"].as_str(),
        Some(m::TESTED_HORIZON)
    );
    assert_eq!(
        compatibility["hooks"].as_u64(),
        Some(u64::from(m::TESTED_HOOKS))
    );
    let toml = read("kiln/mixins/kiln/horizon-mixin.toml");
    assert!(
        toml.contains(&format!("horizon_revision = \"{}\"", m::TESTED_HORIZON)),
        "horizon-mixin.toml"
    );
    let version = format!(
        "--version nightly-{}-{}",
        m::TESTED_NIGHTLY,
        &m::TESTED_HORIZON[..7]
    );
    assert!(
        read("INSTALL.md").contains(&version),
        "INSTALL.md names {version}"
    );
}
