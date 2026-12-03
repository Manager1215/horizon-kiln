// SPDX-License-Identifier: MIT
// horizon-gaps `stations`: a smithing recipe without a template (or addition), and a stonecutting result's
// components. A public child module of `horizon_client::stations`; README.md says what Horizon lacks.
use super::{Smithing, StationRecipes};
use crate::{crafting::Ingredient, items::ItemStack};
use horizon_world::loot::PackOverlay;
use serde_json::Value;
use std::collections::HashMap;
use std::path::Path;
use std::sync::Mutex;

/// The smithing transform recipes whose file leaves out the template or the addition, by id: (template, addition)
/// absent. 26.3's `SmithingTransformRecipe` has both optional; Horizon reads a missing key as an ingredient nothing
/// matches, so such a recipe never matches. Filled by `fill`, read by `smithing`.
static OPTIONAL: Mutex<Option<HashMap<String, (bool, bool)>>> = Mutex::new(None);

/// A recipe's file, as the tables read it: the world's packs' top file for the id, else the resources' own.
fn recipe_json<'a>(
    root: &Path,
    packs: &HashMap<&'a str, &'a [u8]>,
    id: &str,
) -> Option<Value> {
    if let Some(bytes) = packs.get(id) {
        return serde_json::from_slice(bytes).ok();
    }
    let (namespace, path) = id.split_once(':')?;
    let bytes = std::fs::read(root.join(format!("data/{namespace}/recipe/{path}.json"))).ok()?;
    serde_json::from_slice(&bytes).ok()
}

/// What Horizon's station tables lack, filled in from the recipes' files once they are built: a stonecutting result
/// with the components its `result` names (`ItemStackTemplate`: Horizon keeps only the id and the count), and which
/// smithing transform recipes leave out their template or addition.
pub fn fill(recipes: &mut StationRecipes, root: &Path, overlay: &PackOverlay) {
    let packs: HashMap<&str, &[u8]> = overlay
        .kind("recipe")
        .map(|(id, files)| (id, PackOverlay::top(files)))
        .collect();
    for recipe in &mut recipes.stonecutting {
        let Some(v) = recipe_json(root, &packs, &recipe.id) else {
            continue;
        };
        if v["result"].get("components").is_none() {
            continue;
        }
        if let Some(result) = crate::crafting::recipe_result(&v["result"]) {
            recipe.result = result;
        }
    }
    let mut optional = HashMap::new();
    for recipe in &recipes.smithing {
        if let Smithing::Transform { id, .. } = recipe
            && let Some(v) = recipe_json(root, &packs, id)
        {
            let absent = (v.get("template").is_none(), v.get("addition").is_none());
            if absent != (false, false) {
                optional.insert(id.clone(), absent);
            }
        }
    }
    if let Ok(mut slot) = OPTIONAL.lock() {
        *slot = Some(optional);
    }
}

/// `Ingredient.testOptionalIngredient`: an absent ingredient takes only an empty slot, a present one a stack it
/// accepts.
fn fits(ingredient: &Ingredient, absent: bool, stack: Option<&ItemStack>) -> bool {
    match stack {
        None => absent,
        Some(stack) => !absent && ingredient.test(stack),
    }
}

/// `SmithingMenu.createResult` for the slots Horizon's own can't answer, an empty template or addition slot: the
/// first transform recipe without that ingredient whose others match, the base transmuted as Horizon's does. None
/// leaves it to Horizon's (every slot filled, or no such recipe).
pub fn smithing<'a>(
    recipes: &'a StationRecipes,
    template: Option<&ItemStack>,
    base: Option<&ItemStack>,
    addition: Option<&ItemStack>,
) -> Option<(&'a str, ItemStack)> {
    if template.is_some() && addition.is_some() {
        return None;
    }
    let base = base?;
    let optional = OPTIONAL.lock().ok()?;
    let optional = optional.as_ref()?;
    recipes.smithing.iter().find_map(|recipe| {
        let Smithing::Transform {
            id,
            template: t,
            base: b,
            addition: a,
            result,
        } = recipe
        else {
            return None;
        };
        let &(no_template, no_addition) = optional.get(id)?;
        (b.test(base) && fits(t, no_template, template) && fits(a, no_addition, addition))
            .then(|| (id.as_str(), base.transmute(result, 1)))
    })
}

#[cfg(test)]
mod tests {
    use super::*;
    use crate::stations::Stonecutting;

    fn scratch(name: &str) -> std::path::PathBuf {
        let dir = std::env::temp_dir().join(format!("gap-stations-{name}-{}", std::process::id()));
        let _ = std::fs::remove_dir_all(&dir);
        std::fs::create_dir_all(dir.join("data/minecraft/recipe")).unwrap();
        dir
    }

    fn transform(id: &str, template: &[&str], base: &str, addition: &str, result: &str) -> Smithing {
        Smithing::Transform {
            id: id.to_owned(),
            template: Ingredient::of(template.iter().map(|s| (*s).to_owned()).collect()),
            base: Ingredient::of(vec![base.to_owned()]),
            addition: Ingredient::of(vec![addition.to_owned()]),
            result: result.to_owned(),
        }
    }

    #[test]
    fn a_transform_without_a_template_smiths_with_an_empty_template_slot() {
        let root = scratch("smithing");
        let axe = r#"{"type":"minecraft:smithing_transform","base":"minecraft:diamond_axe",
            "addition":"minecraft:netherite_ingot","result":{"id":"minecraft:netherite_axe"}}"#;
        let files = vec![("recipe/minecraft:netherite_axe_smithing".to_owned(), vec![axe.as_bytes().to_vec()])];
        let mut recipes = StationRecipes {
            smithing: vec![
                transform(
                    "minecraft:netherite_axe_smithing",
                    &[],
                    "minecraft:diamond_axe",
                    "minecraft:netherite_ingot",
                    "minecraft:netherite_axe",
                ),
                transform(
                    "minecraft:netherite_hoe_smithing",
                    &["minecraft:netherite_upgrade_smithing_template"],
                    "minecraft:diamond_hoe",
                    "minecraft:netherite_ingot",
                    "minecraft:netherite_hoe",
                ),
            ],
            ..Default::default()
        };
        fill(&mut recipes, &root, &PackOverlay { files: &files });
        let (axe, ingot, hoe) = (
            ItemStack::new("minecraft:diamond_axe", 1),
            ItemStack::new("minecraft:netherite_ingot", 1),
            ItemStack::new("minecraft:diamond_hoe", 1),
        );
        let (id, made) = smithing(&recipes, None, Some(&axe), Some(&ingot)).unwrap();
        assert_eq!((id, &*made.item), ("minecraft:netherite_axe_smithing", "minecraft:netherite_axe"));
        // A recipe that names its template still needs one; an empty base or addition makes nothing.
        assert!(smithing(&recipes, None, Some(&hoe), Some(&ingot)).is_none());
        assert!(smithing(&recipes, None, None, Some(&ingot)).is_none());
        assert!(smithing(&recipes, None, Some(&axe), None).is_none());
        // Every slot filled: Horizon's own answers.
        assert!(smithing(&recipes, Some(&ingot), Some(&axe), Some(&ingot)).is_none());
        let _ = std::fs::remove_dir_all(root);
    }

    #[test]
    fn a_stonecutting_result_keeps_the_components_its_file_names() {
        let root = scratch("stonecutting");
        std::fs::create_dir_all(root.join("data/paint/recipe")).unwrap();
        std::fs::write(
            root.join("data/paint/recipe/alban.json"),
            r#"{"type":"minecraft:stonecutting","ingredient":"minecraft:painting",
              "result":{"id":"minecraft:painting","components":{"minecraft:painting/variant":"minecraft:alban"}}}"#,
        )
        .unwrap();
        std::fs::write(
            root.join("data/minecraft/recipe/stone_slab.json"),
            r#"{"type":"minecraft:stonecutting","ingredient":"minecraft:stone",
              "result":{"id":"minecraft:stone_slab","count":2}}"#,
        )
        .unwrap();
        let cut = |id: &str, input: &str, result: ItemStack| Stonecutting {
            id: id.to_owned(),
            input: Ingredient::of(vec![input.to_owned()]),
            result,
        };
        let mut recipes = StationRecipes {
            stonecutting: vec![
                cut("paint:alban", "minecraft:painting", ItemStack::new("minecraft:painting", 1)),
                cut("minecraft:stone_slab", "minecraft:stone", ItemStack::new("minecraft:stone_slab", 2)),
            ],
            ..Default::default()
        };
        fill(&mut recipes, &root, &PackOverlay::NONE);
        let painting = &recipes.stonecutting[0].result;
        assert_eq!(&*painting.item, "minecraft:painting");
        assert!(painting.extra.is_some(), "the painting keeps its variant");
        assert_eq!(recipes.stonecutting[1].result, ItemStack::new("minecraft:stone_slab", 2));
        let _ = std::fs::remove_dir_all(root);
    }
}
