// Structure mods as Horizon reads them (D-048, D-049). A Java mod's world generation is data Horizon's generator
// reads (structures, structure sets, template pools, processor lists, their `.nbt` pieces, worldgen tags, loot), but
// not from a jar; so are a mod's recipes in the game's own namespace, which Horizon's import leaves out (D-195), and
// its functions, function tags, predicates and item modifiers, which Horizon runs from a world's packs (D-201), and its
// enchantments and their tags, which horizon-gaps' `enchantments` module reads from a world's packs (#240). With
// any Java mod in, the pack also has Fabric's convention tags (`#c:ingots/iron`), which Fabric API brings on Fabric and
// the game's own data lacks (convention_tags.rs, D-201).
// Before a world opens, Kiln copies them out of the mods' jars into `<game folder>/kiln/generated/`:
// `datapack/`, a data pack every world gets (datapack.rs), and `structure/<namespace>/<path>.nbt`, the pieces, where
// structure_template.rs finds them. Ids without a namespace get `minecraft:` and block states take 26.3's shape, as
// Minecraft reads them and Horizon doesn't; a pack overlay made for 26.3 replaces the files it has. Only reads jars
// and writes files: no game types, so `cargo test` covers it.

use std::collections::BTreeMap;
use std::io::Read;
use std::path::{Component, Path, PathBuf};
use std::sync::Mutex;

/// The data pack format of Minecraft 26.3.
pub const PACK_FORMAT: u32 = 121;

/// The mods' jars (names, sizes, times) as last prepared: an unchanged folder isn't copied again.
static PREPARED: Mutex<Option<String>> = Mutex::new(None);

/// What Kiln made of the mods' world generation.
#[derive(Debug, Default, PartialEq, Eq)]
pub struct Generated {
    /// The jars that brought any, by file name.
    pub mods: Vec<String>,
    /// Files in the data pack, and structure pieces.
    pub data: usize,
    pub pieces: usize,
    /// Fabric's convention tags in the data pack: all of them when any Java mod is in, else none.
    pub convention_tags: usize,
    /// JSON files left out because they don't parse, as `jar: path`: one broken file would stop the world.
    pub skipped: Vec<String>,
}

/// `<kiln dir>/generated`.
pub fn generated_dir(kiln_dir: &Path) -> PathBuf {
    kiln_dir.join("generated")
}

/// Copies the world generation of the Java mods in `kiln_dir/mods` into `kiln_dir/generated`, unless the mods are
/// the same as the last time this game did. None when nothing changed.
pub fn prepare(kiln_dir: &Path) -> Option<Generated> {
    let jars = crate::game::kiln::mod_jars(kiln_dir);
    let mut stamp = stamp(&jars);
    if terrain() {
        stamp.push_str("\nterrain");
    }
    let mut prepared = PREPARED.lock().unwrap_or_else(|e| e.into_inner());
    if prepared.as_deref() == Some(stamp.as_str()) {
        return None;
    }
    let generated = generate(&jars, &generated_dir(kiln_dir));
    *prepared = Some(stamp);
    for skipped in &generated.skipped {
        log::warn!("Kiln: left out {skipped}: not JSON Horizon reads");
    }
    if !generated.mods.is_empty() {
        log::info!(
            "Kiln: the data of {} ({} data files, {} structure pieces)",
            generated.mods.join(", "),
            generated.data,
            generated.pieces
        );
    }
    if generated.convention_tags > 0 {
        log::info!(
            "Kiln: {} of Fabric's convention tags ({})",
            generated.convention_tags,
            crate::game::kiln_convention_tags::SOURCE
        );
    }
    Some(generated)
}

pub fn stamp(jars: &[PathBuf]) -> String {
    jars.iter()
        .map(|j| {
            let meta = std::fs::metadata(j).ok();
            let len = meta.as_ref().map_or(0, std::fs::Metadata::len);
            let time = meta
                .and_then(|m| m.modified().ok())
                .and_then(|t| t.duration_since(std::time::UNIX_EPOCH).ok())
                .map_or(0, |d| d.as_secs());
            format!("{}:{len}:{time}", j.display())
        })
        .collect::<Vec<_>>()
        .join("\n")
}

/// Writes `out` afresh from `jars`: the data pack only when some jar has world generation.
pub fn generate(jars: &[PathBuf], out: &Path) -> Generated {
    let _ = std::fs::remove_dir_all(out);
    let pack = out.join("datapack");
    let mut generated = Generated::default();
    for jar in jars {
        let Ok(file) = std::fs::File::open(jar) else {
            continue;
        };
        let Ok(mut zip) = zip::ZipArchive::new(file) else {
            continue;
        };
        let before = (generated.data, generated.pieces);
        for (name, i) in entries(&mut zip) {
            let Some(target) = place(&name, out, &pack) else {
                continue;
            };
            let Ok(mut entry) = zip.by_index(i) else {
                continue;
            };
            let mut bytes = Vec::new();
            if entry.read_to_end(&mut bytes).is_err() {
                continue;
            }
            let piece = target.extension().is_some_and(|e| e == "nbt");
            let bytes = if piece {
                bytes
            } else if target.extension().is_some_and(|e| e == "mcfunction") {
                // Command lines, not JSON: as they are, without a byte order mark.
                match bytes.strip_prefix(b"\xef\xbb\xbf") {
                    Some(rest) => rest.to_vec(),
                    None => bytes,
                }
            } else {
                match json_for_horizon(&name, &bytes) {
                    Some(json) => json,
                    None => {
                        let jar = jar.file_name().unwrap_or_default().to_string_lossy();
                        generated.skipped.push(format!("{jar}: {name}"));
                        continue;
                    }
                }
            };
            if let Some(parent) = target.parent() {
                let _ = std::fs::create_dir_all(parent);
            }
            if std::fs::write(&target, bytes).is_ok() {
                if piece {
                    generated.pieces += 1;
                } else {
                    generated.data += 1;
                }
            }
        }
        if (generated.data, generated.pieces) != before {
            generated.mods.push(
                jar.file_name()
                    .map_or_else(String::new, |n| n.to_string_lossy().into_owned()),
            );
        }
    }
    if !jars.is_empty() {
        inline_predicate_references(&pack);
        generated.convention_tags = convention_tags(&pack);
    }
    if generated.data > 0 || generated.convention_tags > 0 {
        let description = if generated.mods.is_empty() {
            "Kiln: Fabric's convention tags".to_owned()
        } else {
            format!("Kiln: the data of {}", generated.mods.join(", "))
        };
        let mcmeta = serde_json::json!({"pack": {
            "description": description,
            "pack_format": PACK_FORMAT, "min_format": PACK_FORMAT, "max_format": PACK_FORMAT,
        }});
        let _ = std::fs::write(pack.join("pack.mcmeta"), mcmeta.to_string());
    }
    generated
}

/// How deep a predicate's references are followed when inlined: past it a reference stays as it is.
const PREDICATE_DEPTH: usize = 8;

/// A predicate a mod's predicate names by its id where a condition goes (`"terms": ["spawnanimations:has_effect"]`,
/// `"term": "..."`) is the game's reference to that file, which Horizon answers false (D-291: Spawn Animations' exclude
/// skipped every mob). Each such id of a predicate in the pack is replaced by that predicate's own JSON, its references
/// inlined too (to `PREDICATE_DEPTH`, a loop stays a reference). Ids the pack has no file for (the game's) are left.
fn inline_predicate_references(pack: &Path) {
    let data = pack.join("data");
    let Ok(namespaces) = std::fs::read_dir(&data) else {
        return;
    };
    let mut files: BTreeMap<String, (PathBuf, serde_json::Value)> = BTreeMap::new();
    for ns in namespaces.flatten() {
        let namespace = ns.file_name().to_string_lossy().into_owned();
        let root = ns.path().join("predicate");
        let mut stack = vec![root.clone()];
        while let Some(dir) = stack.pop() {
            let Ok(entries) = std::fs::read_dir(&dir) else {
                continue;
            };
            for entry in entries.flatten() {
                let path = entry.path();
                if path.is_dir() {
                    stack.push(path);
                    continue;
                }
                let Some(rel) = path.strip_prefix(&root).ok().and_then(|r| r.to_str()) else {
                    continue;
                };
                let Some(rel) = rel.strip_suffix(".json") else {
                    continue;
                };
                let Some(json) = std::fs::read(&path)
                    .ok()
                    .and_then(|b| serde_json::from_slice::<serde_json::Value>(&b).ok())
                else {
                    continue;
                };
                files.insert(
                    format!("{namespace}:{}", rel.replace('\\', "/")),
                    (path, json),
                );
            }
        }
    }
    let by_id: BTreeMap<String, serde_json::Value> = files
        .iter()
        .map(|(id, (_, json))| (id.clone(), json.clone()))
        .collect();
    for (id, (path, mut json)) in files {
        if inline_terms(&mut json, &by_id, &mut vec![id], 0)
            && let Ok(bytes) = serde_json::to_vec(&json)
        {
            let _ = std::fs::write(path, bytes);
        }
    }
}

/// Inlines the predicate ids in `json`'s condition places (`terms`' items, `term`): whether it changed. `seen` holds the
/// ids being inlined, so a loop stays a reference.
fn inline_terms(
    json: &mut serde_json::Value,
    by_id: &BTreeMap<String, serde_json::Value>,
    seen: &mut Vec<String>,
    depth: usize,
) -> bool {
    let mut changed = false;
    match json {
        serde_json::Value::Object(map) => {
            for (key, value) in map.iter_mut() {
                let place = key == "terms" || key == "term";
                if place {
                    changed |= inline_place(value, by_id, seen, depth);
                } else {
                    changed |= inline_terms(value, by_id, seen, depth);
                }
            }
        }
        serde_json::Value::Array(items) => {
            for item in items {
                changed |= inline_terms(item, by_id, seen, depth);
            }
        }
        _ => {}
    }
    changed
}

/// A condition place: an id (or a list's ids) of a predicate in the pack becomes that predicate's JSON.
fn inline_place(
    value: &mut serde_json::Value,
    by_id: &BTreeMap<String, serde_json::Value>,
    seen: &mut Vec<String>,
    depth: usize,
) -> bool {
    match value {
        serde_json::Value::String(name) => {
            let id = if name.contains(':') {
                name.clone()
            } else {
                format!("minecraft:{name}")
            };
            let Some(target) = by_id.get(&id) else {
                return false;
            };
            if depth >= PREDICATE_DEPTH || seen.contains(&id) {
                return false;
            }
            let mut inlined = target.clone();
            if let serde_json::Value::Object(map) = &mut inlined {
                map.remove("//comment");
            }
            seen.push(id);
            inline_terms(&mut inlined, by_id, seen, depth + 1);
            seen.pop();
            *value = inlined;
            true
        }
        serde_json::Value::Array(items) => {
            let mut changed = false;
            for item in items {
                changed |= inline_place(item, by_id, seen, depth);
            }
            changed
        }
        other => inline_terms(other, by_id, seen, depth),
    }
}

/// Fabric's convention tags (`data/c/tags/<kind>/...`, D-201) into the pack, under the files of the same name a mod
/// carries (`c` tags a mod adds to are copied by Horizon's import, not here). They join the game's and the content
/// mods' tags of the same name, as Fabric API's do on Fabric: none has `replace`. How many it wrote.
fn convention_tags(pack: &Path) -> usize {
    let mut written = 0;
    for (name, json) in crate::game::kiln_convention_tags::TAGS {
        let file = pack.join(format!("data/c/tags/{name}.json"));
        if let Some(parent) = file.parent() {
            let _ = std::fs::create_dir_all(parent);
        }
        if std::fs::write(&file, json).is_ok() {
            written += 1;
        }
    }
    written
}

/// A jar's entries by the name they have in the pack, with their index: an overlay of `pack.mcmeta` made for 26.3's
/// format (`overlay_26_3/data/...`) replaces the base file of the same name, a later overlay an earlier one, as
/// Minecraft applies them. Mods write 26.3's changes there (block states as `id`) and keep the base for older games.
fn entries<R: std::io::Read + std::io::Seek>(zip: &mut zip::ZipArchive<R>) -> Vec<(String, usize)> {
    let overlays = active_overlays(zip);
    let mut by_name = std::collections::BTreeMap::new();
    for i in 0..zip.len() {
        let Some(Ok(name)) = zip.name_for_index(i) else {
            continue;
        };
        let (layer, name) = match name.split_once('/') {
            Some((dir, rest)) if rest.starts_with("data/") => {
                match overlays.iter().position(|o| o == dir) {
                    Some(layer) => (layer + 1, rest.to_owned()),
                    None => continue,
                }
            }
            _ => (0, name.into_owned()),
        };
        let (name, legacy) = name_in_26_3(name);
        // In one layer, 26.3's folder wins over an older game's whatever the jar's order; else the later entry.
        let rank = (layer, !legacy);
        let kept = by_name.entry(name).or_insert((rank, i));
        if rank >= kept.0 {
            *kept = (rank, i);
        }
    }
    by_name
        .into_iter()
        .map(|(name, (_, i))| (name, i))
        .collect()
}

/// A recipe file (`data/<namespace>/recipe/...`, under 26.3's folder name).
fn is_recipe(name: &str) -> bool {
    let mut parts = name.split('/');
    parts.next() == Some("data")
        && parts.next().is_some()
        && matches!(parts.next(), Some("recipe" | "recipes"))
}

/// Whether a recipe's `type` is a mod's own (outside `minecraft`), as Horizon's `custom_type` reads it. A bare type
/// (`crafting_shaped`) is the game's, as Minecraft reads it.
fn of_a_mods_type(recipe: &serde_json::Value) -> bool {
    recipe["type"]
        .as_str()
        .is_some_and(|t| t.contains(':') && !t.starts_with("minecraft:"))
}

/// The fields of a recipe of the game's kinds that hold an ingredient: an item id, `#tag`, or a list of them.
const INGREDIENT_FIELDS: [&str; 4] = ["ingredient", "template", "base", "addition"];

/// A recipe of the game's kinds with `minecraft:` on the ids that name no namespace, as Minecraft reads them and
/// Horizon's reader doesn't (it matches `"type": "minecraft:crafting_shaped"` and the items' full ids): the type, the
/// ingredients (`key`'s values too), the result's id and its components' names. A mod's own type is its code's to
/// read: left as it is. True when it changed any.
fn recipe_ids(recipe: &mut serde_json::Value) -> bool {
    if of_a_mods_type(recipe) {
        return false;
    }
    let serde_json::Value::Object(fields) = recipe else {
        return false;
    };
    let mut changed = false;
    for (key, value) in fields.iter_mut() {
        changed |= match key.as_str() {
            "type" | "result" if value.is_string() => namespace_ids(value),
            "key" => value.as_object_mut().is_some_and(|keys| {
                keys.values_mut()
                    .fold(false, |any, v| ingredient_ids(v) | any)
            }),
            // A shapeless recipe's list of ingredients, each an id, a tag or a list of them.
            "ingredients" => value
                .as_array_mut()
                .is_some_and(|all| all.iter_mut().fold(false, |any, v| ingredient_ids(v) | any)),
            field if INGREDIENT_FIELDS.contains(&field) => ingredient_ids(value),
            "result" => value.as_object_mut().is_some_and(|result| {
                let id = result
                    .get_mut("id")
                    .is_some_and(|id| id.is_string() && namespace_ids(id));
                let components = result
                    .get_mut("components")
                    .and_then(serde_json::Value::as_object_mut)
                    .is_some_and(component_names);
                id | components
            }),
            _ => false,
        };
    }
    changed
}

/// [`namespace_ids`] on an ingredient that is an id or a list of ids (not the older `{"item"}` objects, which 26.3
/// doesn't read either).
fn ingredient_ids(ingredient: &mut serde_json::Value) -> bool {
    match ingredient {
        serde_json::Value::String(_) => namespace_ids(ingredient),
        serde_json::Value::Array(items) if items.iter().all(serde_json::Value::is_string) => {
            namespace_ids(ingredient)
        }
        _ => false,
    }
}

/// A result's component names with `minecraft:` (`custom_data`, and `!food` that removes one). True when it did.
fn component_names(components: &mut serde_json::Map<String, serde_json::Value>) -> bool {
    if components.keys().all(|k| k.contains(':')) {
        return false;
    }
    let old = std::mem::take(components);
    for (name, value) in old {
        let name = if name.contains(':') {
            name
        } else if let Some(bare) = name.strip_prefix('!') {
            format!("!minecraft:{bare}")
        } else {
            format!("minecraft:{name}")
        };
        components.insert(name, value);
    }
    true
}

/// An entry's name under 26.3's folder names, and whether it was under an older game's. Older games' `structures/`,
/// `functions/`, `predicates/`, ... and 26.3's `structure/`, `function/`, `predicate/` hold the same files (`place`
/// puts both in one folder): one name, so an overlay's file replaces the base's, and a jar made for many games keeps
/// 26.3's (Spawn Animations has its 1.20 functions and predicates in the old folders beside its 26.3 ones in the new,
/// later in the jar; the old ones, with predicates in the old format, replaced the new).
fn name_in_26_3(name: String) -> (String, bool) {
    const LEGACY: [(&str, &str); 6] = [
        ("structures", "structure"),
        ("functions", "function"),
        ("predicates", "predicate"),
        ("item_modifiers", "item_modifier"),
        ("enchantments", "enchantment"),
        ("recipes", "recipe"),
    ];
    let parts: Vec<&str> = name.split('/').collect();
    let renamed = match parts.as_slice() {
        ["data", namespace, kind, rest @ ..] if !rest.is_empty() => LEGACY
            .iter()
            .find(|(old, _)| old == kind)
            .map(|(_, new)| format!("data/{namespace}/{new}/{}", rest.join("/"))),
        _ => None,
    };
    let renamed = renamed.or_else(|| match parts.as_slice() {
        [
            "data",
            namespace,
            "tags",
            kind @ ("functions" | "enchantments"),
            rest @ ..,
        ] if !rest.is_empty() => Some(format!(
            "data/{namespace}/tags/{}/{}",
            kind.trim_end_matches('s'),
            rest.join("/")
        )),
        _ => None,
    });
    match renamed {
        Some(n) => (n, true),
        None => (name, false),
    }
}

/// The overlay folders of a jar's `pack.mcmeta` whose formats take in 26.3's, in their order.
fn active_overlays<R: std::io::Read + std::io::Seek>(zip: &mut zip::ZipArchive<R>) -> Vec<String> {
    let Ok(mut mcmeta) = zip.by_name("pack.mcmeta") else {
        return Vec::new();
    };
    let mut bytes = Vec::new();
    if mcmeta.read_to_end(&mut bytes).is_err() {
        return Vec::new();
    }
    let bytes = bytes.strip_prefix(b"\xef\xbb\xbf").unwrap_or(&bytes);
    let Ok(json) = serde_json::from_slice::<serde_json::Value>(bytes) else {
        return Vec::new();
    };
    let Some(list) = json["overlays"]["entries"].as_array() else {
        return Vec::new();
    };
    list.iter()
        .filter(|o| {
            formats(o).is_some_and(|(min, max)| (min..=max).contains(&f64::from(PACK_FORMAT)))
        })
        .filter_map(|o| o["directory"].as_str())
        .filter(|d| {
            !d.is_empty()
                && Path::new(d)
                    .components()
                    .all(|c| matches!(c, Component::Normal(_)))
        })
        .map(str::to_owned)
        .collect()
}

/// An overlay's formats, lowest and highest: `min_format`/`max_format` (a number, or `[major, minor]`), or the older
/// `formats` (a number, `[min, max]` or `{"min_inclusive", "max_inclusive"}`).
fn formats(overlay: &serde_json::Value) -> Option<(f64, f64)> {
    let major = |v: &serde_json::Value| {
        v.as_f64()
            .or_else(|| v.get(0).and_then(serde_json::Value::as_f64))
    };
    if let (Some(min), Some(max)) = (major(&overlay["min_format"]), major(&overlay["max_format"])) {
        return Some((min, max));
    }
    let f = &overlay["formats"];
    if let Some(one) = f.as_f64() {
        return Some((one, one));
    }
    if let (Some(min), Some(max)) = (
        f.get(0).and_then(|v| v.as_f64()),
        f.get(1).and_then(|v| v.as_f64()),
    ) {
        return Some((min, max));
    }
    Some((f["min_inclusive"].as_f64()?, f["max_inclusive"].as_f64()?))
}

/// The world generation Kiln copies: what structures are made of. Not terrain (noise, biomes, dimensions, features):
/// Horizon can refuse a terrain mod's data, and then a whole dimension doesn't open (D-050).
const STRUCTURE_WORLDGEN: [&str; 4] = [
    "structure",
    "structure_set",
    "template_pool",
    "processor_list",
];

/// A mod's terrain (D-050, D-299): its biomes, features, carvers and noise, under 26.3's folder names (26.2 called
/// carvers and features `configured_carver` and `configured_feature`), and its level stems and dimension types.
/// Horizon's generator reads them from a world's packs and keeps a pack's new biomes (the world's biome table adds
/// them); but a terrain mod's file Horizon refuses stops the whole dimension (D-050), so Kiln carries them only when
/// `KILN_TERRAIN` is set: for the terrain mods' tries (Terralith, Incendium, Geophilic) until those pass.
const TERRAIN_WORLDGEN: [(&str, &str); 12] = [
    ("biome", "biome"),
    ("feature", "feature"),
    ("configured_feature", "feature"),
    ("placed_feature", "placed_feature"),
    ("carver", "carver"),
    ("configured_carver", "carver"),
    ("noise_settings", "noise_settings"),
    ("density_function", "density_function"),
    ("noise", "noise"),
    ("material_rule", "material_rule"),
    ("material_condition", "material_condition"),
    ("block_state_provider", "block_state_provider"),
];

/// Whether Kiln carries the mods' terrain (`TERRAIN_WORLDGEN`): `KILN_TERRAIN` set to anything but `0`.
pub fn terrain() -> bool {
    std::env::var("KILN_TERRAIN").is_ok_and(|v| !v.is_empty() && v != "0")
}

/// Where a jar's entry goes, if Kiln copies it: structures' world generation, their tags and loot, recipes, and
/// functions, function tags, predicates and item modifiers, into the data pack (`data/<namespace>/...`), structure pieces to
/// `<out>/structure/<namespace>/<path>.nbt`. Names that would leave the folder are skipped.
fn place(name: &str, out: &Path, pack: &Path) -> Option<PathBuf> {
    place_with(name, out, pack, terrain())
}

/// `place`, with the mods' terrain carried or not.
fn place_with(name: &str, out: &Path, pack: &Path, terrain: bool) -> Option<PathBuf> {
    let path = Path::new(name);
    if !path.components().all(|c| matches!(c, Component::Normal(_))) {
        return None;
    }
    let parts: Vec<&str> = name.split('/').collect();
    let ["data", namespace, kind, rest @ ..] = parts.as_slice() else {
        return None;
    };
    if rest.is_empty() {
        return None;
    }
    match *kind {
        "structure" | "structures" if name.ends_with(".nbt") => {
            Some(out.join("structure").join(namespace).join(rest.join("/")))
        }
        "worldgen" if STRUCTURE_WORLDGEN.contains(&rest[0]) && name.ends_with(".json") => {
            Some(pack.join(name))
        }
        "worldgen" if terrain && name.ends_with(".json") => TERRAIN_WORLDGEN
            .iter()
            .find(|(from, _)| *from == rest[0])
            .map(|(_, to)| {
                pack.join(format!("data/{namespace}/worldgen/{to}"))
                    .join(rest[1..].join("/"))
            }),
        "dimension" | "dimension_type" if terrain && name.ends_with(".json") => {
            Some(pack.join(name))
        }
        "loot_table" if name.ends_with(".json") => Some(pack.join(name)),
        "tags"
            if matches!(rest, ["worldgen", "structure" | "biome", ..])
                && name.ends_with(".json") =>
        {
            Some(pack.join(name))
        }
        // What a mod's commands and ticks run (D-201): Horizon loads functions, function tags (`minecraft:tick`,
        // `minecraft:load`), predicates and item modifiers from a world's packs. Its import carries a content mod's
        // own namespace, but leaves out other namespaces it uses (tschipcraft's menu) and every jar it doesn't import:
        // the same files twice are harmless (a function of the same id replaces, a tag runs each function once).
        // Under 26.3's folder names.
        "function" | "functions" if name.ends_with(".mcfunction") => Some(
            pack.join(format!("data/{namespace}/function"))
                .join(rest.join("/")),
        ),
        "tags" if matches!(rest, ["function" | "functions", _, ..]) && name.ends_with(".json") => {
            Some(
                pack.join(format!("data/{namespace}/tags/function"))
                    .join(rest[1..].join("/")),
            )
        }
        // A mod's data enchantments and their tags (#240): horizon-gaps' `enchantments` module reads a pack's into the
        // registry; Horizon's import carries only a content mod's, so a Java mod's (directional-lunge's replaced
        // `minecraft:lunge`) comes through here. Under 26.3's folder names.
        // Lithostitched's worldgen modifiers (D-342): horizon-gaps' `worldgen` adds their pool, processor list and
        // structure set entries to the generator's files (a mod's houses in vanilla's villages); Horizon's import
        // carries them only for a content mod it ports.
        "lithostitched" if rest[0] == "worldgen_modifier" && name.ends_with(".json") => {
            Some(pack.join(name))
        }
        "enchantment" | "enchantments" if name.ends_with(".json") => Some(
            pack.join(format!("data/{namespace}/enchantment"))
                .join(rest.join("/")),
        ),
        "tags"
            if matches!(rest, ["enchantment" | "enchantments", _, ..])
                && name.ends_with(".json") =>
        {
            Some(
                pack.join(format!("data/{namespace}/tags/enchantment"))
                    .join(rest[1..].join("/")),
            )
        }
        // A mod's item tags (D-255) and all its recipes (D-195, D-255, D-280), in any namespace: Horizon's import
        // carries only the namespaces a content mod's id or its own files name, and nothing of a jar it doesn't
        // import, so a pure recipe pack (`data/crafting/recipe/bell.json`) or a mod's recipes in the game's namespace
        // never reach the game but through here. A recipe of a mod's own type (Sherd Duplication's) is matched by its
        // code, which asks for its tags: Horizon keeps it in `Recipes::custom`, where Kiln's crafting finds it. The
        // world's packs add and replace recipes of any namespace; the same file twice is harmless (a tag's values
        // join, a recipe of the same id replaces). Under 26.3's folder names; `json_for_horizon` names bare ids.
        "tags" if matches!(rest, ["item" | "items", _, ..]) && name.ends_with(".json") => Some(
            pack.join(format!("data/{namespace}/tags/item"))
                .join(rest[1..].join("/")),
        ),
        "recipe" | "recipes" if name.ends_with(".json") => Some(
            pack.join(format!("data/{namespace}/recipe"))
                .join(rest.join("/")),
        ),
        "predicate" | "predicates" if name.ends_with(".json") => Some(
            pack.join(format!("data/{namespace}/predicate"))
                .join(rest.join("/")),
        ),
        "item_modifier" | "item_modifiers" if name.ends_with(".json") => Some(
            pack.join(format!("data/{namespace}/item_modifier"))
                .join(rest.join("/")),
        ),
        _ => None,
    }
}

/// A JSON file as Horizon reads it, which is stricter than Minecraft: without a byte order mark; in structures'
/// world generation, block states in 26.3's shape and `minecraft:` on ids that name no namespace (`"type":
/// "jigsaw"`, `ocean`, `#is_ocean`), as in a tag's values. None when it isn't JSON at all.
fn json_for_horizon(name: &str, bytes: &[u8]) -> Option<Vec<u8>> {
    let bytes = bytes.strip_prefix(b"\xef\xbb\xbf").unwrap_or(bytes);
    let mut json: serde_json::Value = serde_json::from_slice(bytes).ok()?;
    // Tags first: `data/<ns>/tags/worldgen/...` is a tag, not world generation.
    let mut changed = if is_recipe(name) {
        recipe_ids(&mut json)
    } else if name.contains("/tags/") {
        json.get_mut("values").is_some_and(namespace_ids)
    } else if name.contains("/worldgen/") {
        block_states(&mut json) | namespace_fields(&mut json)
    } else {
        return Some(bytes.to_vec());
    };
    // A mod's items in an item tag, optional too (D-255): an item of a jar Horizon doesn't import names nothing there.
    if name.contains("/tags/worldgen/biome/")
        || name.contains("/tags/item/")
        || name.contains("/tags/items/")
    {
        changed |= json.get_mut("values").is_some_and(mod_biomes_optional);
    }
    if changed {
        serde_json::to_vec(&json).ok()
    } else {
        Some(bytes.to_vec())
    }
}

/// A biome tag's entries naming a mod's biomes (or biome tags), made optional: Kiln doesn't bring mods' biomes, and a
/// required entry that names nothing drops the whole tag (vanilla ones too, such as `minecraft:is_nether`, when a
/// terrain mod adds its biomes to them). True when it changed any.
fn mod_biomes_optional(values: &mut serde_json::Value) -> bool {
    let serde_json::Value::Array(entries) = values else {
        return false;
    };
    let mut changed = false;
    for entry in entries {
        let id = match entry {
            serde_json::Value::String(id) => id.clone(),
            serde_json::Value::Object(o) => o
                .get("id")
                .and_then(|i| i.as_str())
                .unwrap_or_default()
                .to_owned(),
            _ => continue,
        };
        if id.trim_start_matches('#').starts_with("minecraft:") {
            continue;
        }
        *entry = serde_json::json!({"id": id, "required": false});
        changed = true;
    }
    changed
}

/// The fields of structures' world generation that hold ids (of structures, pools, pieces, types, processors,
/// blocks, biomes), which Minecraft reads with `minecraft:` when they name no namespace. Not the fields that hold
/// names of their own (`projection`, `step`, `terrain_adaptation`, heightmaps).
const ID_FIELDS: [&str; 18] = [
    "type",
    "biomes",
    "start_pool",
    "start_jigsaw_name",
    "structure",
    "other_set",
    "fallback",
    "element_type",
    "location",
    "feature",
    "processors",
    "processor_type",
    "predicate_type",
    "rottable_blocks",
    "block",
    "tag",
    "Name",
    "id",
];

/// [`namespace_ids`] on every [`ID_FIELDS`] field, at any depth. True when it changed any.
fn namespace_fields(value: &mut serde_json::Value) -> bool {
    match value {
        serde_json::Value::Object(fields) => fields.iter_mut().fold(false, |any, (key, v)| {
            let id = ID_FIELDS.contains(&key.as_str())
                && match v {
                    serde_json::Value::String(_) => namespace_ids(v),
                    serde_json::Value::Array(items)
                        if items.iter().all(serde_json::Value::is_string) =>
                    {
                        namespace_ids(v)
                    }
                    _ => false,
                };
            namespace_fields(v) | id | any
        }),
        serde_json::Value::Array(items) => items
            .iter_mut()
            .fold(false, |any, v| namespace_fields(v) | any),
        _ => false,
    }
}

/// Block and fluid states in 26.3's shape: older games write `{"Name": ..., "Properties": {...}}`, 26.3's codec
/// reads `{"id": ..., "properties": {...}}` (Horizon's carry-over does the same, `horizon-port-pack`'s `worldgen.rs`).
/// Horizon refuses a processor list with an old one, and with it every pool that names the list. True when it
/// changed any.
fn block_states(value: &mut serde_json::Value) -> bool {
    match value {
        serde_json::Value::Object(o) => {
            let state = o.get("Name").is_some_and(serde_json::Value::is_string)
                && o.keys().all(|k| k == "Name" || k == "Properties");
            if state {
                if let Some(name) = o.remove("Name") {
                    o.insert("id".into(), name);
                }
                if let Some(properties) = o.remove("Properties") {
                    o.insert("properties".into(), properties);
                }
                return true;
            }
            o.values_mut().fold(false, |any, v| block_states(v) | any)
        }
        serde_json::Value::Array(items) => {
            items.iter_mut().fold(false, |any, v| block_states(v) | any)
        }
        _ => false,
    }
}

/// Adds `minecraft:` to ids that have no namespace, in a string, a list, or `{"id": ...}` entries. True when it did.
fn namespace_ids(value: &mut serde_json::Value) -> bool {
    match value {
        serde_json::Value::String(id) if !id.contains(':') => {
            *id = match id.strip_prefix('#') {
                Some(tag) => format!("#minecraft:{tag}"),
                None => format!("minecraft:{id}"),
            };
            true
        }
        serde_json::Value::Array(items) => items
            .iter_mut()
            .fold(false, |any, v| namespace_ids(v) | any),
        serde_json::Value::Object(entry) => entry.get_mut("id").is_some_and(namespace_ids),
        _ => false,
    }
}

#[cfg(test)]
mod tests {
    use super::*;
    use std::io::Write;

    fn jar(dir: &Path, name: &str, files: &[(&str, &[u8])]) -> PathBuf {
        let path = dir.join(name);
        let mut zip = zip::ZipWriter::new(std::fs::File::create(&path).unwrap());
        for (name, bytes) in files {
            zip.start_file(*name, zip::write::SimpleFileOptions::default())
                .unwrap();
            zip.write_all(bytes).unwrap();
        }
        zip.finish().unwrap();
        path
    }

    fn scratch(name: &str) -> PathBuf {
        let dir =
            std::env::temp_dir().join(format!("kiln-structures-{name}-{}", std::process::id()));
        let _ = std::fs::remove_dir_all(&dir);
        std::fs::create_dir_all(&dir).unwrap();
        dir
    }

    #[test]
    fn a_structure_mods_data_becomes_a_pack_and_pieces() {
        let dir = scratch("ship");
        let ship = jar(
            &dir,
            "ship.jar",
            &[
                ("fabric.mod.json", br#"{"id": "ship"}"#),
                ("com/ship/Ship.class", b"\xca\xfe\xba\xbe"),
                (
                    "data/ship/worldgen/structure/ship.json",
                    br##"{"type": "minecraft:jigsaw", "biomes": ["ocean", "minecraft:river", "#is_beach"]}"##,
                ),
                (
                    "data/ship/worldgen/structure_set/ship.json",
                    br#"{"structures": [{"structure": "ship:ship", "weight": 1}]}"#,
                ),
                (
                    "data/ship/tags/worldgen/biome/has_ship.json",
                    br##"{"values": ["ocean", {"id": "deep_ocean", "required": false}, "ship:reef", "#ship:seas"]}"##,
                ),
                ("data/ship/structure/hull/big.nbt", b"\x1f\x8b nbt"),
                ("data/ship/structure/hull/notes.txt", b"not a piece"),
                ("data/ship/loot_table/chests/hold.json", br#"{"pools": []}"#),
                ("data/ship/loot_table/readme.md", b"# not a table"),
                ("data/ship/tags/block/sails.json", br#"{"values": ["ship:sail"]}"#),
                (
                    "data/ship/tags/worldgen/biome/has_wreck.json",
                    br#"{"values": ["ship:reef", {"id": "ship:lagoon"}]}"#,
                ),
                (
                    "data/ship/worldgen/template_pool/bom.json",
                    b"\xef\xbb\xbf{\"elements\": []}",
                ),
                ("data/ship/worldgen/processor_list/broken.json", b"{not json"),
                ("data/minecraft/worldgen/noise_settings/end.json", b"{}"),
                ("data/ship/worldgen/biome/sea.json", b"{}"),
                ("data/ship/recipe/sail.json", b"{}"),
                ("assets/ship/icon.png", b"png"),
                ("data/ship/worldgen/../../escape.json", b"{}"),
            ],
        );
        let plain = jar(
            &dir,
            "timer.jar",
            &[("fabric.mod.json", br#"{"id": "timer"}"#)],
        );
        let out = dir.join("generated");
        let generated = generate(&[plain, ship], &out);
        assert_eq!(
            generated,
            Generated {
                mods: vec!["ship.jar".into()],
                data: 7,
                pieces: 1,
                convention_tags: crate::game::kiln_convention_tags::TAGS.len(),
                skipped: vec!["ship.jar: data/ship/worldgen/processor_list/broken.json".into()],
            }
        );
        let pack = out.join("datapack");
        let structure: serde_json::Value = serde_json::from_slice(
            &std::fs::read(pack.join("data/ship/worldgen/structure/ship.json")).unwrap(),
        )
        .unwrap();
        assert_eq!(
            structure["biomes"],
            serde_json::json!(["minecraft:ocean", "minecraft:river", "#minecraft:is_beach"])
        );
        let tag: serde_json::Value = serde_json::from_slice(
            &std::fs::read(pack.join("data/ship/tags/worldgen/biome/has_ship.json")).unwrap(),
        )
        .unwrap();
        assert_eq!(tag["values"][0], "minecraft:ocean");
        assert_eq!(tag["values"][1]["id"], "minecraft:deep_ocean");
        assert_eq!(
            tag["values"][2],
            serde_json::json!({"id": "ship:reef", "required": false}),
            "a mod's biome Kiln doesn't bring is optional"
        );
        assert_eq!(
            tag["values"][3],
            serde_json::json!({"id": "#ship:seas", "required": false})
        );
        // A tag of the mod's biomes only, one of them an entry of its own: both optional.
        let wreck: serde_json::Value = serde_json::from_slice(
            &std::fs::read(pack.join("data/ship/tags/worldgen/biome/has_wreck.json")).unwrap(),
        )
        .unwrap();
        assert_eq!(
            wreck["values"],
            serde_json::json!([{"id": "ship:reef", "required": false}, {"id": "ship:lagoon", "required": false}])
        );
        // Structures' loot comes; block tags don't (item tags do, D-255).
        assert!(pack.join("data/ship/loot_table/chests/hold.json").is_file());
        assert!(!pack.join("data/ship/tags/block").exists());
        assert_eq!(
            std::fs::read(out.join("structure/ship/hull/big.nbt")).unwrap(),
            b"\x1f\x8b nbt"
        );
        assert_eq!(
            std::fs::read(pack.join("data/ship/worldgen/template_pool/bom.json")).unwrap(),
            br#"{"elements": []}"#,
            "without its byte order mark"
        );
        assert!(
            !pack
                .join("data/ship/worldgen/processor_list/broken.json")
                .exists()
        );
        assert!(
            !pack.join("data/minecraft/worldgen/noise_settings").exists(),
            "terrain stays out"
        );
        assert!(!pack.join("data/ship/worldgen/biome").exists());
        assert!(pack.join("pack.mcmeta").is_file());
        assert!(
            pack.join("data/ship/recipe/sail.json").is_file(),
            "a mod's recipes of any namespace (D-280)"
        );
        assert!(!dir.join("escape.json").exists() && !out.join("escape.json").exists());
    }

    #[test]
    fn terrain_comes_only_with_kiln_terrain() {
        let name = "data/terra/worldgen/configured_feature/rock.json";
        let (out, pack) = (Path::new("/o"), Path::new("/o/datapack"));
        assert_eq!(place_with(name, out, pack, false), None);
        assert_eq!(
            place_with("data/minecraft/dimension/overworld.json", out, pack, false),
            None
        );
        assert_eq!(
            place_with(name, out, pack, true),
            Some(pack.join("data/terra/worldgen/feature/rock.json"))
        );
        assert_eq!(
            place_with("data/terra/worldgen/biome/cliffs.json", out, pack, true),
            Some(pack.join("data/terra/worldgen/biome/cliffs.json"))
        );
        assert_eq!(
            place_with("data/minecraft/dimension/overworld.json", out, pack, true),
            Some(pack.join("data/minecraft/dimension/overworld.json"))
        );
        // Structures' world generation comes either way, and Lithostitched's modifiers (D-342).
        assert!(place_with("data/terra/worldgen/structure/spire.json", out, pack, false).is_some());
        assert_eq!(
            place_with("data/er/lithostitched/worldgen_modifier/plains_house.json", out, pack, false),
            Some(pack.join("data/er/lithostitched/worldgen_modifier/plains_house.json"))
        );
        assert_eq!(place_with("data/er/lithostitched/fast_noise_config/a.json", out, pack, false), None);
    }

    #[test]
    fn without_java_mods_there_is_no_pack() {
        let dir = scratch("none");
        let out = dir.join("generated");
        std::fs::create_dir_all(out.join("datapack")).unwrap();
        std::fs::write(out.join("datapack/pack.mcmeta"), "old").unwrap();
        assert_eq!(generate(&[], &out), Generated::default());
        assert!(
            !out.join("datapack/pack.mcmeta").exists(),
            "an old pack goes"
        );
    }

    // cha-s's recipes name `#c:ingots/iron`, Fabric API's tag, which the game's data hasn't (#239).
    #[test]
    fn with_any_java_mod_the_pack_has_fabrics_convention_tags() {
        let dir = scratch("conventions");
        let plain = jar(
            &dir,
            "timer.jar",
            &[("fabric.mod.json", br#"{"id": "timer"}"#)],
        );
        let out = dir.join("generated");
        let generated = generate(&[plain], &out);
        assert_eq!((generated.data, generated.pieces), (0, 0));
        assert!(generated.mods.is_empty());
        assert_eq!(
            generated.convention_tags,
            crate::game::kiln_convention_tags::TAGS.len()
        );
        assert!(generated.convention_tags > 400);
        let tags = out.join("datapack/data/c/tags");
        let iron = read_json(tags.join("item/ingots/iron.json"));
        assert_eq!(iron["values"], serde_json::json!(["minecraft:iron_ingot"]));
        let ingots = read_json(tags.join("item/ingots.json"));
        assert!(
            ingots["values"]
                .as_array()
                .unwrap()
                .contains(&serde_json::json!({"id": "#c:ingots/iron", "required": false}))
        );
        for kind in ["block", "fluid", "entity_type", "enchantment"] {
            assert!(tags.join(kind).is_dir(), "{kind}");
        }
        assert!(!tags.join("worldgen").exists(), "biome tags stay Horizon's");
        for (name, json) in crate::game::kiln_convention_tags::TAGS {
            let tag: serde_json::Value = serde_json::from_str(json).unwrap();
            assert!(
                tag.get("replace").is_none(),
                "{name} joins, doesn't replace"
            );
            for v in tag["values"].as_array().unwrap() {
                let id = v.as_str().or_else(|| v["id"].as_str()).unwrap();
                let id = id.trim_start_matches('#');
                assert!(
                    id.starts_with("minecraft:") || id.starts_with("c:"),
                    "{name}: {id}"
                );
            }
        }
        let mcmeta = read_json(out.join("datapack/pack.mcmeta"));
        assert_eq!(
            mcmeta["pack"]["description"],
            "Kiln: Fabric's convention tags"
        );
    }

    // Spawn Animations' exclude names its other predicates by id, which Horizon answers false (D-291).
    #[test]
    fn a_predicates_reference_to_another_of_the_pack_is_inlined() {
        let dir = scratch("predicate-references");
        let mods = jar(
            &dir,
            "spawnanimations.jar",
            &[
                (
                    "data/sa/predicate/exclude.json",
                    br#"{"//comment": "c", "type": "minecraft:all_of", "terms": ["sa:has_effect",
                        {"type": "minecraft:inverted", "term": "sa:loop"}, "minecraft:not_in_pack"]}"#,
                ),
                (
                    "data/sa/predicate/has_effect.json",
                    br#"{"//comment": "c", "type": "minecraft:inverted", "term": "sa:sub/leaf"}"#,
                ),
                (
                    "data/sa/predicate/sub/leaf.json",
                    br#"{"type": "minecraft:entity_properties", "entity": "this", "predicate": {}}"#,
                ),
                (
                    "data/sa/predicate/loop.json",
                    br#"{"type": "minecraft:inverted", "term": "sa:loop"}"#,
                ),
            ],
        );
        let out = dir.join("generated");
        generate(&[mods], &out);
        let data = out.join("datapack/data/sa/predicate");
        let exclude = read_json(data.join("exclude.json"));
        assert_eq!(
            exclude["terms"][0],
            serde_json::json!({"type": "minecraft:inverted", "term":
                {"type": "minecraft:entity_properties", "entity": "this", "predicate": {}}})
        );
        // A loop is inlined once, then stays a reference; an id the pack has no file for stays as it is.
        assert_eq!(
            exclude["terms"][1]["term"],
            serde_json::json!({"type": "minecraft:inverted", "term": "sa:loop"})
        );
        assert_eq!(exclude["terms"][2], "minecraft:not_in_pack");
        assert_eq!(read_json(data.join("loop.json"))["term"], "sa:loop");
    }

    // standby's commands run `function standby:new`; winterys-dynamic-lights runs by `minecraft:tick` (#240).
    #[test]
    fn the_26_3_folder_wins_over_an_older_games_in_any_order() {
        let dir = scratch("legacy-folders");
        let mods = jar(
            &dir,
            "spawnanimations.jar",
            &[
                // 26.3's first, then the old folders (Spawn Animations' order).
                ("data/sa/function/main.mcfunction", b"say new"),
                (
                    "data/sa/predicate/exclude.json",
                    br#"{"type": "minecraft:all_of", "terms": []}"#,
                ),
                (
                    "data/sa/tags/function/load.json",
                    br#"{"values": ["sa:new"]}"#,
                ),
                ("data/sa/functions/main.mcfunction", b"say old"),
                (
                    "data/sa/predicates/exclude.json",
                    br#"{"condition": "minecraft:all_of", "terms": []}"#,
                ),
                (
                    "data/sa/tags/functions/load.json",
                    br#"{"values": ["sa:old"]}"#,
                ),
                ("data/sa/functions/only_old.mcfunction", b"say only old"),
                // The old first, then 26.3's: the same.
                ("data/sa/structures/well.nbt", b"old piece"),
                ("data/sa/structure/well.nbt", b"new piece"),
                ("data/sa/item_modifiers/name.json", b"[\"old\"]"),
                ("data/sa/item_modifier/name.json", b"[\"new\"]"),
            ],
        );
        let out = dir.join("generated");
        let generated = generate(&[mods], &out);
        let data = out.join("datapack/data/sa");
        assert_eq!(
            std::fs::read(data.join("function/main.mcfunction")).unwrap(),
            b"say new"
        );
        assert_eq!(
            read_json(data.join("predicate/exclude.json"))["type"],
            "minecraft:all_of"
        );
        assert_eq!(
            read_json(data.join("tags/function/load.json"))["values"],
            serde_json::json!(["sa:new"])
        );
        assert_eq!(
            std::fs::read(data.join("function/only_old.mcfunction")).unwrap(),
            b"say only old",
            "a file only the old folder has still comes"
        );
        assert_eq!(
            std::fs::read(out.join("structure/sa/well.nbt")).unwrap(),
            b"new piece"
        );
        assert_eq!(
            read_json(data.join("item_modifier/name.json")),
            serde_json::json!(["new"])
        );
        assert_eq!((generated.data, generated.pieces), (5, 1), "each file once");
    }

    #[test]
    fn functions_and_their_tags_join_the_pack() {
        let dir = scratch("functions");
        let bom = b"\xef\xbb\xbfsay hi\n";
        let mods = jar(
            &dir,
            "lights.jar",
            &[
                ("data/wdl/function/tick.mcfunction", b"function wdl:light\n"),
                ("data/wdl/function/sub/light.mcfunction", bom),
                ("data/wdl/functions/old.mcfunction", b"say old"),
                ("data/wdl/function/notes.txt", b"no"),
                (
                    "data/minecraft/tags/function/tick.json",
                    br#"{"values": ["wdl:tick"]}"#,
                ),
                (
                    "data/minecraft/tags/functions/load.json",
                    br#"{"values": ["wdl:load"]}"#,
                ),
                (
                    "data/wdl/predicate/light1.json",
                    br#"{"condition": "minecraft:random_chance"}"#,
                ),
                ("data/wdl/item_modifiers/name.json", b"[]"),
            ],
        );
        let out = dir.join("generated");
        let generated = generate(&[mods], &out);
        assert_eq!(generated.data, 7);
        assert_eq!(generated.mods, ["lights.jar"]);
        let data = out.join("datapack/data");
        assert_eq!(
            std::fs::read(data.join("wdl/function/tick.mcfunction")).unwrap(),
            b"function wdl:light\n"
        );
        assert_eq!(
            std::fs::read(data.join("wdl/function/sub/light.mcfunction")).unwrap(),
            b"say hi\n",
            "without the byte order mark"
        );
        assert!(
            data.join("wdl/function/old.mcfunction").is_file(),
            "26.3's folder name"
        );
        assert!(!data.join("wdl/function/notes.txt").exists());
        assert_eq!(
            read_json(data.join("minecraft/tags/function/tick.json"))["values"],
            serde_json::json!(["wdl:tick"])
        );
        assert!(data.join("minecraft/tags/function/load.json").is_file());
        assert!(data.join("wdl/predicate/light1.json").is_file());
        assert!(data.join("wdl/item_modifier/name.json").is_file());
    }

    #[test]
    fn enchantments_and_their_tags_join_the_pack() {
        let dir = scratch("enchantments");
        let mods = jar(
            &dir,
            "lunge.jar",
            &[
                (
                    "data/minecraft/enchantment/lunge.json",
                    br#"{"max_level": 3}"#,
                ),
                ("data/lunge/enchantments/old/dash.json", b"{}"),
                ("data/lunge/enchantment/readme.md", b"no"),
                (
                    "data/minecraft/tags/enchantment/treasure.json",
                    br#"{"values": ["lunge:old/dash"]}"#,
                ),
                (
                    "data/minecraft/tags/enchantments/curse.json",
                    br#"{"values": []}"#,
                ),
            ],
        );
        let out = dir.join("generated");
        let generated = generate(&[mods], &out);
        assert_eq!(generated.data, 4);
        let data = out.join("datapack/data");
        assert_eq!(
            read_json(data.join("minecraft/enchantment/lunge.json"))["max_level"],
            3
        );
        assert!(
            data.join("lunge/enchantment/old/dash.json").is_file(),
            "26.3's folder name"
        );
        assert!(!data.join("lunge/enchantment/readme.md").exists());
        assert_eq!(
            read_json(data.join("minecraft/tags/enchantment/treasure.json"))["values"],
            serde_json::json!(["lunge:old/dash"])
        );
        assert!(data.join("minecraft/tags/enchantment/curse.json").is_file());
    }

    #[test]
    fn recipes_in_the_games_namespace_join_the_pack() {
        let dir = scratch("recipes");
        let bom = b"\xef\xbb\xbf{\"type\": \"minecraft:stonecutting\"}";
        let mods = jar(
            &dir,
            "rational.jar",
            &[
                (
                    "data/minecraft/recipe/bell.json",
                    br#"{"type": "minecraft:crafting_shaped"}"#,
                ),
                ("data/minecraft/recipe/slab/oak.json", bom),
                ("data/minecraft/recipes/old_folder.json", b"{}"),
                ("data/minecraft/recipe/broken.json", b"{not json"),
                ("data/minecraft/recipe/readme.txt", b"no"),
                // Recipes of the game's kinds in any namespace are Kiln's too (D-280): Horizon's import carries only the
                // namespaces a content mod names, a pure recipe pack's (`crafting`) never.
                (
                    "data/rational/recipe/own.json",
                    br#"{"type": "minecraft:crafting_shaped"}"#,
                ),
                ("data/rational/recipe/plain.json", b"{}"),
                (
                    "data/crafting/recipe/bell.json",
                    br##"{"type": "crafting_shaped", "pattern": ["S"],
                        "key": {"S": "stick", "T": "#planks", "C": "#c:ingots", "L": ["oak_log", "minecraft:dirt"]},
                        "result": {"id": "bell", "count": 2,
                            "components": {"custom_data": {"a": 1}, "!food": {}, "minecraft:lore": []}}}"##,
                ),
                (
                    "data/guns/recipes/ammo.json",
                    br#"{"type": "crafting_shapeless", "ingredients": ["gunpowder", ["stick", "flint"]], "result": "arrow"}"#,
                ),
                (
                    "data/an/recipe/boots.json",
                    br##"{"type": "smithing_transform", "template": "netherite_upgrade_smithing_template",
                        "base": ["copper_sword"], "addition": "#iron", "result": {"id": "an:gilded"}}"##,
                ),
                // One of the mod's own type is its code's to read, as it is; the mod's item tags are Kiln's (D-255).
                (
                    "data/rational/recipe/copy.json",
                    br#"{"type": "rational:copy", "item": "stick"}"#,
                ),
                (
                    "data/rational/tags/item/own.json",
                    br#"{"values": ["minecraft:brick", "rational:gem"]}"#,
                ),
                ("data/rational/tags/items/old.json", br#"{"values": []}"#),
            ],
        );
        let out = dir.join("generated");
        let generated = generate(&[mods], &out);
        let recipe = out.join("datapack/data/minecraft/recipe");
        assert_eq!(generated.data, 11);
        assert_eq!(generated.mods, ["rational.jar"]);
        assert_eq!(
            generated.skipped,
            ["rational.jar: data/minecraft/recipe/broken.json"]
        );
        assert!(recipe.join("bell.json").is_file());
        assert!(
            recipe.join("old_folder.json").is_file(),
            "1.21's folder name, 26.3's"
        );
        assert_eq!(
            std::fs::read(recipe.join("slab/oak.json")).unwrap(),
            &bom[3..],
            "without the byte order mark Horizon's reader refuses"
        );
        let rational = out.join("datapack/data/rational");
        assert!(rational.join("recipe/own.json").is_file());
        assert!(rational.join("recipe/plain.json").is_file());
        assert_eq!(
            read_json(rational.join("recipe/copy.json")),
            serde_json::json!({"type": "rational:copy", "item": "stick"}),
            "a mod's own type is left as it is"
        );
        let data = out.join("datapack/data");
        let bell = read_json(data.join("crafting/recipe/bell.json"));
        assert_eq!(
            bell["type"], "minecraft:crafting_shaped",
            "a bare type is the game's"
        );
        assert_eq!(
            bell["key"],
            serde_json::json!({"S": "minecraft:stick", "T": "#minecraft:planks", "C": "#c:ingots",
                "L": ["minecraft:oak_log", "minecraft:dirt"]})
        );
        assert_eq!(bell["result"]["id"], "minecraft:bell");
        assert_eq!(bell["result"]["count"], 2);
        assert_eq!(
            bell["result"]["components"],
            serde_json::json!({"minecraft:custom_data": {"a": 1}, "!minecraft:food": {}, "minecraft:lore": []})
        );
        assert_eq!(
            read_json(data.join("guns/recipe/ammo.json")),
            serde_json::json!({"type": "minecraft:crafting_shapeless",
                "ingredients": ["minecraft:gunpowder", ["minecraft:stick", "minecraft:flint"]],
                "result": "minecraft:arrow"}),
            "1.21's folder name, 26.3's"
        );
        let boots = read_json(data.join("an/recipe/boots.json"));
        assert_eq!(
            boots["template"],
            "minecraft:netherite_upgrade_smithing_template"
        );
        assert_eq!(boots["base"], serde_json::json!(["minecraft:copper_sword"]));
        assert_eq!(boots["addition"], "#minecraft:iron");
        assert_eq!(boots["result"]["id"], "an:gilded");
        let own: serde_json::Value =
            serde_json::from_slice(&std::fs::read(rational.join("tags/item/own.json")).unwrap())
                .unwrap();
        assert_eq!(
            own["values"],
            serde_json::json!(["minecraft:brick", {"id": "rational:gem", "required": false}]),
            "a mod's item Horizon may not have is optional"
        );
        assert!(
            rational.join("tags/item/old.json").is_file(),
            "1.21's folder name, 26.3's"
        );
        assert!(!recipe.join("readme.txt").exists());
        assert!(out.join("datapack/pack.mcmeta").is_file());
    }

    #[test]
    fn unchanged_mods_are_not_copied_again() {
        let dir = scratch("again");
        std::fs::create_dir_all(dir.join("mods")).unwrap();
        jar(
            &dir.join("mods"),
            "ship.jar",
            &[(
                "data/ship/worldgen/structure/ship.json",
                br#"{"biomes": "ocean"}"#,
            )],
        );
        assert_eq!(prepare(&dir).map(|g| g.data), Some(1));
        assert!(
            dir.join("generated/datapack/data/ship/worldgen/structure/ship.json")
                .is_file()
        );
        assert_eq!(prepare(&dir), None);
        std::fs::remove_file(dir.join("mods/ship.jar")).unwrap();
        assert_eq!(prepare(&dir), Some(Generated::default()));
    }

    fn read_json(path: PathBuf) -> serde_json::Value {
        serde_json::from_slice(&std::fs::read(path).unwrap()).unwrap()
    }

    // Mingen 7.3 writes `"type": "jigsaw"`: Horizon knew no such structure type, and 28 of its 30 structures were
    // never located; the two with `minecraft:jigsaw` were (#80).
    #[test]
    fn ids_without_a_namespace_get_minecraft_in_structures_world_generation() {
        let dir = scratch("ids");
        let mod_jar = jar(
            &dir,
            "mingen.jar",
            &[
                (
                    "data/mingen/worldgen/structure/well.json",
                    br#"{"type": "jigsaw", "biomes": ["forest"], "start_pool": "mingen:well", "step": "surface_structures",
                        "start_height": {"type": "uniform", "min_inclusive": {"absolute": 0}}, "project_start_to_heightmap": "WORLD_SURFACE_WG"}"#,
                ),
                (
                    "data/mingen/worldgen/structure_set/well.json",
                    br#"{"structures": [{"structure": "mingen:well", "weight": 1}], "placement": {"type": "random_spread",
                        "spacing": 30, "separation": 10, "salt": 1, "exclusion_zone": {"other_set": "villages", "chunk_count": 4}}}"#,
                ),
                (
                    "data/mingen/worldgen/template_pool/well.json",
                    br#"{"fallback": "empty", "elements": [{"weight": 1, "element": {"element_type": "single_pool_element",
                        "location": "mingen:well", "projection": "rigid", "processors": "empty"}}]}"#,
                ),
                (
                    "data/mingen/worldgen/processor_list/mossy.json",
                    br#"{"processors": [{"processor_type": "rule", "rules": [{"input_predicate": {"predicate_type":
                        "random_block_match", "block": "cobblestone", "probability": 0.3}, "location_predicate":
                        {"predicate_type": "always_true"}, "output_state": {"id": "mossy_cobblestone"}}]}]}"#,
                ),
            ],
        );
        let out = dir.join("generated");
        assert_eq!(generate(&[mod_jar], &out).data, 4);
        let wg = out.join("datapack/data/mingen/worldgen");
        let structure = read_json(wg.join("structure/well.json"));
        assert_eq!(structure["type"], "minecraft:jigsaw");
        assert_eq!(structure["biomes"], serde_json::json!(["minecraft:forest"]));
        assert_eq!(structure["start_height"]["type"], "minecraft:uniform");
        assert_eq!(
            structure["step"], "surface_structures",
            "a name of its own, not an id"
        );
        assert_eq!(structure["project_start_to_heightmap"], "WORLD_SURFACE_WG");
        let set = read_json(wg.join("structure_set/well.json"));
        assert_eq!(set["placement"]["type"], "minecraft:random_spread");
        assert_eq!(
            set["placement"]["exclusion_zone"]["other_set"],
            "minecraft:villages"
        );
        assert_eq!(set["structures"][0]["structure"], "mingen:well");
        let pool = read_json(wg.join("template_pool/well.json"));
        assert_eq!(pool["fallback"], "minecraft:empty");
        let element = &pool["elements"][0]["element"];
        assert_eq!(element["element_type"], "minecraft:single_pool_element");
        assert_eq!(element["processors"], "minecraft:empty");
        assert_eq!(element["projection"], "rigid");
        let rule = &read_json(wg.join("processor_list/mossy.json"))["processors"][0];
        assert_eq!(rule["processor_type"], "minecraft:rule");
        assert_eq!(
            rule["rules"][0]["input_predicate"]["predicate_type"],
            "minecraft:random_block_match"
        );
        assert_eq!(
            rule["rules"][0]["input_predicate"]["block"],
            "minecraft:cobblestone"
        );
        assert_eq!(
            rule["rules"][0]["output_state"]["id"],
            "minecraft:mossy_cobblestone"
        );
    }

    #[test]
    fn block_states_take_26_3s_shape() {
        let mut list = serde_json::json!({"processors": [
            {"processor_type": "minecraft:block_ignore", "blocks": [{"Name": "minecraft:structure_void"}]},
            {"processor_type": "minecraft:rule", "rules": [{"output_state":
                {"Name": "minecraft:oak_stairs", "Properties": {"facing": "east"}}}]},
        ]});
        assert!(block_states(&mut list));
        assert_eq!(
            list["processors"][0]["blocks"][0],
            serde_json::json!({"id": "minecraft:structure_void"})
        );
        assert_eq!(
            list["processors"][1]["rules"][0]["output_state"],
            serde_json::json!({"id": "minecraft:oak_stairs", "properties": {"facing": "east"}})
        );
        let mut other = serde_json::json!({"Name": "a pool's name", "elements": []});
        assert!(
            !block_states(&mut other),
            "not a state: it has more than Name and Properties"
        );
        assert!(!block_states(&mut list), "already 26.3's");
    }

    // Small Structures 0.6 keeps its pools for older games in `data/` and 26.3's (block states as `id`) in the
    // overlay `overlay_26_3` of its pack.mcmeta; Kiln read only `data/`, and none of its 22 structures was located.
    #[test]
    fn an_overlay_made_for_26_3_replaces_the_base_files() {
        let dir = scratch("overlay");
        let pool = |state: &str| {
            format!(
                r#"{{"elements": [{{"weight": 1, "element": {{"element_type": "minecraft:single_pool_element", "location": "small:well",
                "processors": [{{"processor_type": "minecraft:block_ignore", "blocks": [{{"{state}": "minecraft:structure_void"}}]}}]}}}}]}}"#
            )
        };
        let (old, new) = (pool("Name"), pool("id"));
        let mod_jar = jar(
            &dir,
            "small.jar",
            &[
                (
                    "pack.mcmeta",
                    br#"{"pack": {"pack_format": 121.0, "min_format": 88, "max_format": 121.0}, "overlays": {"entries": [
                        {"directory": "overlay_26_3", "min_format": 121, "max_format": 121},
                        {"directory": "overlay_old", "formats": [48, 57]},
                        {"directory": "../escape", "min_format": 121, "max_format": 121}]}}"#,
                ),
                ("data/small/worldgen/template_pool/well.json", old.as_bytes()),
                ("overlay_26_3/data/small/worldgen/template_pool/well.json", new.as_bytes()),
                ("data/small/loot_table/chests/well.json", br#"{"pools": [], "from": "base"}"#),
                ("overlay_old/data/small/loot_table/chests/well.json", br#"{"pools": [], "from": "old"}"#),
                ("overlay_26_3/data/small/loot_table/chests/camp.json", br#"{"pools": []}"#),
                ("__MACOSX/data/small/worldgen/template_pool/._well.json", b"\x00\x05junk"),
                // Mingen 7.3: the base's pieces in older games' `structures/`, the overlay's in `structure/`.
                ("data/small/structures/well.nbt", b"old piece"),
                ("overlay_26_3/data/small/structure/well.nbt", b"new piece"),
            ],
        );
        let out = dir.join("generated");
        let generated = generate(&[mod_jar], &out);
        assert_eq!(generated.data, 3);
        assert_eq!(generated.pieces, 1, "one piece, in two folders");
        assert_eq!(
            std::fs::read(out.join("structure/small/well.nbt")).unwrap(),
            b"new piece"
        );
        assert!(generated.skipped.is_empty(), "{:?}", generated.skipped);
        let pack = out.join("datapack/data/small");
        let well = read_json(pack.join("worldgen/template_pool/well.json"));
        assert_eq!(
            well["elements"][0]["element"]["processors"][0]["blocks"][0],
            serde_json::json!({"id": "minecraft:structure_void"}),
            "the overlay's file"
        );
        assert_eq!(
            read_json(pack.join("loot_table/chests/well.json"))["from"],
            "base",
            "not for 26.3"
        );
        assert!(
            pack.join("loot_table/chests/camp.json").is_file(),
            "only in the overlay"
        );
        assert!(
            !out.join("datapack/data/small/worldgen/template_pool/._well.json")
                .exists()
        );
    }

    #[test]
    fn overlay_formats_in_each_way_pack_mcmeta_writes_them() {
        let f = |v: serde_json::Value| formats(&v);
        assert_eq!(
            f(serde_json::json!({"min_format": 121, "max_format": 121.0})),
            Some((121., 121.))
        );
        assert_eq!(
            f(serde_json::json!({"min_format": [94, 1], "max_format": [121, 0]})),
            Some((94., 121.))
        );
        assert_eq!(f(serde_json::json!({"formats": 121})), Some((121., 121.)));
        assert_eq!(
            f(serde_json::json!({"formats": [48, 57]})),
            Some((48., 57.))
        );
        assert_eq!(
            f(serde_json::json!({"formats": {"min_inclusive": 100, "max_inclusive": 130}})),
            Some((100., 130.))
        );
        assert_eq!(f(serde_json::json!({"directory": "x"})), None);
    }
}
