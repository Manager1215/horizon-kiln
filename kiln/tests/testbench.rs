// The testbench (mods/kiln-testbench) under Kiln with real Java, as the game drives it: how many of its probes Kiln
// serves. In Minecraft with Fabric every probe passes (its gametest), so the rest is what Kiln doesn't do yet. Needs a
// JDK and the jars from `sh tools/build-java.sh`; the report lands in target/kiln/testbench-report.txt.
//
//   sh tools/build-java.sh && cargo test -p horizon-kiln-mod --test testbench -- --ignored --nocapture

use std::path::Path;
use std::time::{Duration, Instant};

use horizon_kiln_mod::game::kiln as m;
use horizon_kiln_mod::game::kiln_jvm::Play;

/// Probes that pass under Kiln today without the game's resources. Raise it when Kiln learns more; it never goes down.
/// With them (KILN_RESOURCES), every probe passes: the five left read the game's own text, files, registries and
/// items' durability.
const PASSING: usize = 151;

/// A chunk's blocks as the game writes them for Java (D-186): 24 sections of air from y -64, but the chunk at 1, -1
/// holds diamond ore at 26, 69, -4, a chunk east of the player's feet (its section from y 64, cell x 10, y 5, z 12).
fn chunk_blocks(x: i32, z: i32) -> String {
    let mut sections = vec!["minecraft:air".to_owned(); 24];
    if (x, z) == (1, -1) {
        let mut cells = vec!["00"; 4096];
        cells[5 << 8 | 12 << 4 | 10] = "01";
        sections[(64 + 64) / 16] =
            format!("minecraft:air|minecraft:diamond_ore#{}", cells.concat());
    }
    sections.join(";")
}

#[test]
#[ignore = "needs a JDK and sh tools/build-java.sh"]
fn the_testbench_measures_kiln() {
    let built = Path::new(env!("CARGO_MANIFEST_DIR")).join("../target/kiln");
    let testbench = m::jars(&built.join("testbench"));
    assert!(
        built.join("kiln-runtime.jar").is_file() && testbench.len() == 1,
        "run sh tools/build-java.sh first"
    );
    let game = std::env::temp_dir().join(format!("kiln-testbench-{}", std::process::id()));
    let _ = std::fs::remove_dir_all(&game);
    std::fs::create_dir_all(game.join("kiln/mods")).unwrap();
    std::fs::create_dir_all(game.join("kiln/lib")).unwrap();
    std::fs::copy(
        built.join("kiln-runtime.jar"),
        game.join("kiln/kiln-runtime.jar"),
    )
    .unwrap();
    // The libraries Minecraft ships, as a release puts them beside Kiln's runtime.
    for jar in m::jars(&built.join("lib")) {
        std::fs::copy(&jar, game.join("kiln/lib").join(jar.file_name().unwrap())).unwrap();
    }
    std::fs::copy(
        &testbench[0],
        game.join("kiln/mods")
            .join(testbench[0].file_name().unwrap()),
    )
    .unwrap();
    let data = game.join("horizon-mods/.horizon-mod-data/kiln");
    std::fs::create_dir_all(&data).unwrap();
    let report = m::kiln_dir(&data).join("config/kiln_testbench/report.txt");

    // In a world from the start, ticking faster than a game would: the testbench reports after 60 ticks there.
    let in_world = m::Snapshot {
        connected: true,
        in_world: true,
        paused: false,
        game_time: 100,
        dimension: "minecraft:overworld".into(),
        advancements: None,
        // The window's player, as Horizon's game hands them over: not the stand-in's defaults.
        player: Some(m::PlayerSnapshot {
            uuid: 0x1234_5678_9abc_4ef0_9234_5678_9abc_def0,
            name: "Kiln".into(),
            dimension: "minecraft:overworld".into(),
            position: [10.5, 70.0, -3.25],
            game_mode: 1,
            health: 17.0,
            main: Some(("minecraft:diamond".into(), 3)),
            off: None,
            attributes: Vec::new(),
            experience: (5, 0.5, 63),
            ..Default::default()
        }),
        // The window's own state as Horizon's game hands it over: single player, the player list (the player alone, in
        // their world), a thunderstorm in a forest on Hard, a torch's light beside the player, a 1708x960 window at GUI
        // scale 4, the pointer near the middle, no screen open, the chunks around
        // the player (render distance 2) and the player under Speed II for ten seconds. A creative player (who may fly
        // and takes no harm) standing on the ground on a stormy morning, looking a little down and to the side,
        // with the diamonds in the first hotbar slot, the one in hand; the options' defaults, in English.
        // Not zeros: what the testbench reads, it checks, and a stand-in answering 0 would pass on zeros.
        state: m::WindowState {
            single_player: true,
            day_time: 1000,
            // A thunderstorm, so the sky is darker than the morning's alone.
            weather: (1.0, 1.0),
            height: (-64, 384),
            light: (3, 15),
            food: (18, 2.5),
            may_fly: true,
            invulnerable: true,
            on_ground: true,
            velocity: [0.0, -0.0784, 0.0],
            rotation: (30.0, -20.0),
            selected: 0,
            inventory: vec![(
                0,
                m::Worn {
                    slot: "mainhand",
                    item: "minecraft:diamond".into(),
                    count: 3,
                    damage: 0,
                    max_damage: 0,
                },
            )],
            fov: 70.0,
            render_distance: 2,
            gui_scale: 4,
            language: "en_us".into(),
            difficulty: "hard".into(),
            biome: "minecraft:forest".into(),
            players: vec![m::Listed {
                uuid: 0x1234_5678_9abc_4ef0_9234_5678_9abc_def0,
                name: "Kiln".into(),
                game_mode: 1,
                latency: 0,
            }],
            window: [1708, 960, 4],
            cursor: [213.5, 120.0],
            screen: "playing".into(),
            chunks: (-2..=2)
                .flat_map(|x| (-3..=1).map(move |z| [x, z]))
                .collect(),
            effects: vec![m::ActiveEffect {
                id: "speed".into(),
                duration: 200,
                amplifier: 1,
                ambient: false,
                visible: true,
            }],
            ..m::WindowState::default()
        },
        // What the player holds, as the game hands it over: the diamonds in hand (the selected hotbar slot's).
        equipment: vec![m::Worn {
            slot: "mainhand",
            item: "minecraft:diamond".into(),
            count: 3,
            damage: 0,
            max_damage: 0,
        }],
        ..m::Snapshot::default()
    };
    // The game's prepared resources (its language files), when KILN_RESOURCES names them: the probes reading the
    // game's text answer then.
    if let Some(resources) = std::env::var_os("KILN_RESOURCES") {
        horizon_kiln_mod::game::kiln_jvm::set_resources(Path::new(&resources));
    }
    // The window draws frames from the start: a second of them before the world, so the frame rate is counted.
    let title = Instant::now();
    while title.elapsed() < Duration::from_millis(1100) {
        m::frame(|| in_world.clone());
        std::thread::sleep(Duration::from_millis(16));
    }
    // Only a hang fails on this: how fast Java answers on a busy computer is no matter here (D-266).
    let deadline = Instant::now() + Duration::from_secs(120);
    let mut chat = Vec::new();
    // What the game would do between ticks: send what the mods sent as the player (the server answers a command in
    // the chat, as a message of the game's), play what they played, draw what they drew.
    let (mut sent, mut played) = (Vec::new(), Vec::new());
    let mut answer = None;
    let mut ticks = 0;
    let mut inventory_at = None;
    while !report.is_file() {
        assert!(Instant::now() < deadline, "no report; chat: {chat:?}");
        ticks += 1;
        let mut snapshot = in_world.clone();
        // The player opens their inventory for a few ticks, between the testbench's world probes (Java's 20th tick in
        // the world) and its report (its 60th): at Java's 30th, not the game's, since a Java slow to start misses
        // the game's ticks past `AHEAD` (D-266) and would run its world probes with the inventory open. Java caught
        // up first, so it gets each of them (none is past `AHEAD`).
        if inventory_at.is_none() && m::java_done() >= 30 {
            chat.extend(m::settle(Duration::from_secs(120)));
            inventory_at = Some(ticks);
        }
        if inventory_at.is_some_and(|at| ticks < at + 4) {
            snapshot.state.screen = "inventory".into();
        }
        snapshot.state.messages.extend(answer.take());
        // The chunks Java asked for, with the game's next tick: air, but for a block of diamond ore a chunk east of the
        // player, under their feet (level.farBlock reads it).
        snapshot.state.chunk_blocks = m::wanted_chunks(8)
            .into_iter()
            .map(|(x, z)| (x, z, chunk_blocks(x, z)))
            .collect();
        chat.extend(m::tick(&data, || None, || vec![6; 128], snapshot.clone()));
        // Frames between ticks, as the game draws them.
        for _ in 0..2 {
            chat.extend(m::frame(|| snapshot.clone()));
        }
        for (attended, command) in m::take_sent() {
            if command == "help help" {
                answer = Some((false, "/help [<command>]".to_owned()));
            }
            sent.push((attended, command));
        }
        played.extend(m::take_played());
        // At the game's pace. What the game answers a probe (the server's reply to its command, the chunk Java asked
        // for) reaches Java with the next tick it takes, at most `AHEAD` of its ticks later, however busy the
        // computer (D-266): well before the LATE probes, 40 ticks after the world's, check it.
        std::thread::sleep(m::TICK);
    }
    // What Java said after the report, then a tick more.
    chat.extend(m::settle(Duration::from_secs(120)));
    chat.extend(m::tick(&data, || None, || vec![6; 128], in_world.clone()));
    played.extend(m::take_played());
    let text = std::fs::read_to_string(&report).unwrap();
    std::fs::write(built.join("testbench-report.txt"), &text).unwrap();
    println!("{text}");

    let score = text.lines().nth(1).unwrap_or_default();
    let passing: usize = score
        .split(' ')
        .next()
        .and_then(|n| n.parse().ok())
        .unwrap_or_else(|| panic!("no score in the report: {score}"));
    println!("Kiln: {score}");
    // The testbench's client command is the game's to hand to Java when typed; the game's own commands aren't. What
    // it sent as the player (client.sendCommand) is the game's to send.
    assert!(
        m::client_command("kiln_testbench"),
        "the testbench's client command isn't known"
    );
    assert!(!m::client_command("help"));
    // The chat box completes it.
    assert!(
        m::client_commands().contains(&"kiln_testbench"),
        "{:?}",
        m::client_commands()
    );
    assert!(
        sent.contains(&(true, "help help".to_owned())),
        "the testbench's command wasn't sent"
    );
    // What the probes played is the game's to play: the UI's click (at the player), the orb's sound and a particle
    // where the player is, a system toast.
    let sound = |id: &str| {
        played.iter().find_map(|p| match p {
            Play::Sound { id: s, at, .. } if s == id => Some(*at),
            _ => None,
        })
    };
    assert_eq!(sound("minecraft:ui.button.click"), Some(None), "{played:?}");
    assert_eq!(
        sound("minecraft:entity.experience_orb.pickup"),
        Some(Some([10.5, 70.0, -3.25])),
        "{played:?}"
    );
    // The particles, the one seen far away, past the limit and both, each where it was asked for, moving as asked.
    for (particle, y, moving) in [
        ("minecraft:happy_villager", 72.0, [0.125, 0.25, -0.5]),
        ("minecraft:end_rod", 73.0, [0.25, 0.0, 0.0]),
        ("minecraft:flame", 74.0, [0.0, 0.25, 0.0]),
        ("minecraft:cloud", 75.0, [0.0, 0.0, 0.25]),
    ] {
        assert!(
            played
                .iter()
                .any(|p| matches!(p, Play::Particle { id, at, velocity }
                if id == particle && *at == [10.5, y, -3.25] && *velocity == moving)),
            "{particle}: {played:?}"
        );
    }
    // The sound at a block's middle.
    assert_eq!(
        sound("minecraft:entity.item.pickup"),
        Some(Some([10.5, 75.5, -3.5])),
        "{played:?}"
    );
    // A sound at the player plays where they are; one their player makes at a place plays there, and one made by no one
    // isn't the client's to play.
    assert_eq!(
        sound("minecraft:block.ender_chest.open"),
        Some(Some([10.5, 70.0, -3.25])),
        "{played:?}"
    );
    assert_eq!(
        sound("minecraft:block.chest.open"),
        Some(Some([10.5, 76.0, -3.25])),
        "{played:?}"
    );
    assert_eq!(sound("minecraft:block.anvil.land"), None, "{played:?}");
    // What the probes read of the world is what the game said: the storm, its darker sky, the torch's light, Hard, the
    // forest, the morning's time, the overworld's sea.
    let read = |probe: &str| {
        text.lines()
            .find_map(|line| {
                let mut words = line.split_whitespace();
                (words.next() == Some("PASS") && words.nth(1) == Some(probe)).then(|| {
                    line.split_whitespace()
                        .skip(3)
                        .collect::<Vec<_>>()
                        .join(" ")
                })
            })
            .unwrap_or_else(|| panic!("{probe} didn't pass: {text}"))
    };
    assert_eq!(read("level.weather"), "raining true, thundering true");
    assert_eq!(read("level.daylight"), "bright false, sky darkened 5");
    assert_eq!(read("level.light"), "10 (block 3, sky 15)");
    assert_eq!(read("level.difficulty"), "HARD");
    assert_eq!(read("level.biome"), "minecraft:forest");
    assert_eq!(read("level.clockTime"), "1000");
    assert_eq!(read("level.height"), "-64..319, sea 63");
    // The block a chunk away is the one the game gave for it when Java asked.
    assert_eq!(read("level.farBlock"), "minecraft:diamond_ore");
    assert_eq!(read("level.chunkSections"), "24 sections from -4");
    assert!(
        played
            .iter()
            .any(|p| matches!(p, Play::Toast { title, message, millis, .. }
            if title == "Kiln Testbench" && message == "toast probe" && *millis == 5000.0)),
        "{played:?}"
    );
    // What the probes wrote is the game's to show: the chat probe's line and the player's system message in the chat,
    // and the two overlay messages (Kiln shows them in the chat too).
    for line in [
        "[Kiln Testbench] chat probe",
        "[Kiln Testbench] player probe",
    ] {
        assert!(
            chat.iter().any(|c| c == line),
            "{line:?} not in the chat: {chat:?}"
        );
    }
    assert_eq!(
        chat.iter().filter(|c| *c == "Kiln Testbench").count(),
        2,
        "{chat:?}"
    );
    assert!(
        passing >= PASSING,
        "{passing} probes pass under Kiln, {PASSING} did before"
    );
    if std::env::var_os("KILN_RESOURCES").is_some() {
        assert_eq!(
            score.split(' ').nth(2),
            Some(passing.to_string().as_str()),
            "with the game's resources: {score}"
        );
    }
}
