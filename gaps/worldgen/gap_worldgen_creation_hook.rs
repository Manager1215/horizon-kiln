// SPDX-License-Identifier: MIT
// RETURN of `creation_worldgen_overrides` (horizon-gaps, `worldgen`): the Create screen's packs' worldgen, with their
// Lithostitched modifiers applied and rewritten as gap_worldgen_hook.rs does a world's.
fn gap_worldgen_creation_overrides(
    value: horizon_world::worldgen::overrides::WorldgenOverrides,
    pack_dir: Option<&std::path::Path>,
    resources: &std::path::Path,
    data_packs: &[String],
) -> horizon_world::worldgen::overrides::WorldgenOverrides {
    use horizon_world::worldgen::overrides::gap_worldgen;
    let mut overrides = value;
    let empty = std::path::PathBuf::new();
    let packs =
        horizon_client::datapack::discover_with_features(pack_dir.unwrap_or(&empty), resources);
    let mut modifiers = Vec::new();
    let mut spaces = std::collections::BTreeSet::from(["minecraft".to_owned()]);
    for pack in data_packs.iter().filter_map(|id| packs.iter().find(|p| &p.id == id)) {
        for file in pack.list("data/") {
            if let Some((ns, _)) = file.strip_prefix("data/").and_then(|r| r.split_once('/')) {
                spaces.insert(ns.to_owned());
            }
            if let Some(id) = gap_worldgen::modifier_id(&file)
                && let Some(json) = pack.read(&file).and_then(|b| String::from_utf8(b).ok())
            {
                modifiers.push((id, json));
            }
        }
    }
    if !modifiers.is_empty() {
        let game: std::collections::BTreeMap<&str, std::collections::BTreeMap<String, String>> =
            ["template_pools", "processor_lists", "structure_sets"]
                .into_iter()
                .map(|bundle| {
                    let path = resources.join("worldgen").join(format!("{bundle}.json"));
                    let map = std::fs::read_to_string(path)
                        .ok()
                        .and_then(|t| serde_json::from_str(&t).ok())
                        .unwrap_or_default();
                    (bundle, map)
                })
                .collect();
        let file = |bundle: &str, id: &str| {
            overrides
                .entries(bundle)
                .find(|(k, _)| *k == id)
                .map(|(_, json)| json.to_owned())
                .or_else(|| game.get(bundle)?.get(id).cloned())
        };
        let loaded = |m: &str| spaces.contains(m);
        let added = gap_worldgen::apply_modifiers(&modifiers, &loaded, &file);
        for (bundle, id, json) in added {
            overrides.set(bundle, &id, json);
        }
    }
    let get = |bundle: &str| {
        overrides
            .entries(bundle)
            .map(|(id, json)| (id.to_owned(), json.to_owned()))
            .collect()
    };
    let changed = gap_worldgen::rewrite_bundles(&get);
    for (bundle, id, json) in changed {
        overrides.set(bundle, &id, json);
    }
    overrides
}
