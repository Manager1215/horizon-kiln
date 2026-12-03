// A player's state set by a Java mod's server command (#132, D-273), with real Java: Kiln's test mod
// (kiln/test-mods/player-state) sets the player's game mode (`ServerPlayer.setGameMode`, as Better Gamemode's /gm does)
// and gives and takes off an effect (`addEffect`, `removeEffect`, as a warp mod's countdown does). The game's side is a
// `command` effect (D-250) with the game's own `/gamemode` or `/effect` for `@s`, which horizon.rs runs as an operator
// would, quietly.
// Needs a JDK and the jars from `sh tools/build-java.sh`.
//
//   sh tools/build-java.sh && cargo test -p horizon-kiln-mod --test player_state -- --ignored --nocapture

use std::path::{Path, PathBuf};
use std::time::{Duration, Instant};

use horizon_kiln_mod::game::kiln as m;
use serde_json::json;

/// A game folder with Kiln, the libraries and the test mod; returns it and the mod's data folder inside it.
fn game_folder() -> (PathBuf, PathBuf) {
    let built = Path::new(env!("CARGO_MANIFEST_DIR")).join("../target/kiln");
    let jar = built.join("test/kiln-test-player-state.jar");
    assert!(jar.is_file(), "run sh tools/build-java.sh first");
    let game = std::env::temp_dir().join(format!("kiln-player-state-{}", std::process::id()));
    let _ = std::fs::remove_dir_all(&game);
    let kiln = game.join("kiln");
    std::fs::create_dir_all(kiln.join("mods")).unwrap();
    std::fs::create_dir_all(kiln.join("lib")).unwrap();
    std::fs::copy(
        built.join("kiln-runtime.jar"),
        kiln.join("kiln-runtime.jar"),
    )
    .unwrap();
    for lib in m::jars(&built.join("lib")) {
        std::fs::copy(&lib, kiln.join("lib").join(lib.file_name().unwrap())).unwrap();
    }
    std::fs::copy(&jar, kiln.join("mods/kiln-test-player-state.jar")).unwrap();
    let data = game.join("horizon-mods/.horizon-mod-data/kiln");
    std::fs::create_dir_all(&data).unwrap();
    (game, data)
}

/// The player Kiln in the overworld at 0.5 65 0.5.
fn player() -> m::PlayerSnapshot {
    m::PlayerSnapshot {
        uuid: 0x00c0_ffee,
        name: "Kiln".into(),
        dimension: "minecraft:overworld".into(),
        position: [0.5, 65.0, 0.5],
        game_mode: 0,
        health: 20.0,
        attributes: vec![("minecraft:max_health".into(), 20.0, 20.0)],
        ..Default::default()
    }
}

fn feedback(outcome: &m::Outcome) -> Vec<serde_json::Value> {
    outcome
        .effects
        .iter()
        .filter_map(|e| match e {
            m::Effect::Feedback(v) => Some(v.clone()),
            _ => None,
        })
        .collect()
}

/// The game commands the call left for the game to run (D-250's `command` effect), by their line.
fn commands(outcome: &m::Outcome) -> Vec<(String, u8, bool, String)> {
    outcome
        .effects
        .iter()
        .filter_map(|e| match e {
            m::Effect::Command {
                dimension,
                permission,
                quiet,
                line,
                ..
            } => Some((dimension.clone(), *permission, *quiet, line.clone())),
            _ => None,
        })
        .collect()
}

#[test]
#[ignore = "needs a JDK and sh tools/build-java.sh"]
fn a_mods_game_mode_and_effects_reach_the_game_as_its_own_commands() {
    let (game, data) = game_folder();
    let snapshot = m::Snapshot {
        connected: true,
        in_world: true,
        game_time: 10,
        dimension: "minecraft:overworld".into(),
        ..m::Snapshot::default()
    };
    let world = game.join("world");
    let mut nothing = |_: &[String]| String::new();
    let deadline = Instant::now() + Duration::from_secs(20);
    while !m::server_commands_stale() {
        assert!(
            Instant::now() < deadline,
            "the mod's commands were never announced"
        );
        m::tick(&data, || None, || vec![6; 128], snapshot.clone());
        std::thread::sleep(m::TICK);
    }
    assert!(m::server_commands(&world, 11, &mut nothing).is_some_and(|u| !u.is_empty()));
    let run = |line: &str| {
        m::server_command(&world, 12, 0, line, &player(), &mut |_: &[String]| {
            String::new()
        })
        .expect("the command answers")
    };
    let gamemode = |mode: &str| {
        vec![(
            "minecraft:overworld".to_owned(),
            2,
            true,
            format!("gamemode {mode} @s"),
        )]
    };

    // Creative: the Java player has the mode and its abilities at once; the game sets it with its own /gamemode, as an
    // operator would, quietly, though the player isn't one.
    let creative = run("pstest mode creative");
    assert_eq!(creative.result, m::UseResult::Success, "{creative:?}");
    assert_eq!(commands(&creative), gamemode("creative"), "{creative:?}");
    assert_eq!(
        feedback(&creative),
        [
            json!({"text": "true creative true spectator false mayfly true flying false instabuild true mayBuild true invulnerable true"})
        ]
    );
    // Spectator flies and doesn't build; adventure doesn't build or fly.
    let spectator = run("pstest mode spectator");
    assert_eq!(commands(&spectator), gamemode("spectator"));
    assert_eq!(
        feedback(&spectator),
        [
            json!({"text": "true creative false spectator true mayfly true flying true instabuild false mayBuild false invulnerable true"})
        ]
    );
    let adventure = run("pstest mode adventure");
    assert_eq!(commands(&adventure), gamemode("adventure"));
    assert_eq!(
        feedback(&adventure),
        [
            json!({"text": "true creative false spectator false mayfly false flying false instabuild false mayBuild false invulnerable false"})
        ]
    );
    // The mode they are in already: false, as the game's, and nothing for the game.
    let same = run("pstest mode survival");
    assert!(commands(&same).is_empty(), "{same:?}");
    assert_eq!(
        feedback(&same),
        [
            json!({"text": "false creative false spectator false mayfly false flying false instabuild false mayBuild true invulnerable false"})
        ]
    );

    // Blindness II for 590 ticks, particles hidden: the game's /effect give for 30 seconds (rounded up). Then level I
    // for a minute: taken too, as the game keeps a weaker, longer effect hidden under the stronger one; a level I for a
    // second isn't.
    let blind = run("pstest blind");
    assert_eq!(
        commands(&blind),
        [
            (
                "minecraft:overworld".to_owned(),
                2,
                true,
                "effect give @s minecraft:blindness 30 1 true".to_owned()
            ),
            (
                "minecraft:overworld".to_owned(),
                2,
                true,
                "effect give @s minecraft:blindness 60 0 false".to_owned()
            )
        ],
        "{blind:?}"
    );
    assert_eq!(feedback(&blind), [json!({"text": "true true false true"})]);
    // Taken off by the game's /effect clear; this call's player didn't have it in Java (a new call, a new player).
    let see = run("pstest see");
    assert_eq!(
        commands(&see),
        [(
            "minecraft:overworld".to_owned(),
            2,
            true,
            "effect clear @s minecraft:blindness".to_owned()
        )]
    );
    assert_eq!(feedback(&see), [json!({"text": "false"})]);
    let _ = std::fs::remove_dir_all(&game);
}
