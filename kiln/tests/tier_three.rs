// The game's members the census's mods with 11 and more missing symbols name, written by hand (D-345): SwingSource's
// constants, FriendlyByteBuf's nullable values by a stream codec, ModelLayers' armour sets and ArmorModelSet, the
// menus' and PlayerInfo's constructors, Level.recipeAccess, PotionsPredicate.ofPotion.
// Needs a JDK on PATH and the jars from `sh tools/build-java.sh`:
//     sh tools/build-java.sh && cargo test -p horizon-kiln-mod --test tier_three -- --ignored --nocapture

use std::path::Path;
use std::process::Command;

#[test]
#[ignore = "needs a JDK and sh tools/build-java.sh"]
fn tier_three_members_are_the_games() {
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
        .arg(repo.join("kiln/tests/TierThree.java"))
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
            "swing [NONE, PREDICTED, SERVER_ONLY] true",
            "nullable 7 null 0",
            "armour minecraft:player#helmet boots leggings true",
            "placeholder true",
            "members 4 4 2 RecipeAccess PotionsPredicate ArmorModelSet",
        ]
    );
}
