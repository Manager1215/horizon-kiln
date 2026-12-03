// The interfaces the Fabric API injects into the game's classes, on Kiln's stand-ins (D-346): a mod built with Loom
// calls `Item.allowComponentsUpdateAnimation` or `BlockStateModel.emitQuads` on the game's class itself.
// Needs a JDK on PATH and the jars from `sh tools/build-java.sh`:
//     sh tools/build-java.sh && cargo test -p horizon-kiln-mod --test injected_interfaces -- --ignored --nocapture

use std::path::Path;
use std::process::Command;

#[test]
#[ignore = "needs a JDK and sh tools/build-java.sh"]
fn the_games_classes_have_the_fabric_apis_injected_interfaces() {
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
        .arg(repo.join("kiln/tests/InjectedInterfaces.java"))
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
            "Item FabricItem true",
            "BlockStateModel FabricBlockStateModel true",
            "BlockStateModelPart FabricBlockStateModelPart true",
            "ModelManager FabricModelManager true",
            "BlockGetter FabricBlockGetter true",
            "BlockAndTintGetter FabricBlockGetter true",
            "BlockEntity RenderDataBlockEntity true",
            "TextureAtlas FabricTextureAtlas true",
            "RecipeManager FabricRecipeManager true",
            "ValueInput FabricValueInput true",
            "Block FabricBlock true",
            "BlockBehaviour$Properties FabricBlock$FabricProperties true",
            "GuiRenderState FabricRenderState true",
            "LevelRenderState FabricRenderState true",
            "SkyRenderState FabricRenderState true",
            "PlayerRenderState FabricRenderState true",
            "CameraRenderState FabricRenderState true",
            "members true true true ShaderManager boolean",
            "dimension -64",
            "data v d null",
            "item true false",
        ]
    );
}
