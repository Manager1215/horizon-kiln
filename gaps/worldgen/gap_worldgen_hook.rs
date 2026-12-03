// SPDX-License-Identifier: MIT
// RETURN of `worldgen_overrides_of` (horizon-gaps, `worldgen`): the world's packs' structures, sets, pools and
// processor lists the generator is built from, with the packs' Lithostitched modifiers applied to them (and to the
// game's own, which then come from the packs) and what Horizon doesn't read rewritten as what it does
// (gap_worldgen.rs). Not a hook on `StructureRegistry::new` or `Processor::decode`: they return `Result<Self, _>`,
// which this Nightly's mixin tool can't answer for.
fn gap_worldgen_overrides(
    value: (horizon_world::worldgen::overrides::WorldgenOverrides, Vec<String>,),
    world_root: &std::path::Path,
    resources: &std::path::Path,
    enabled_features: &[String],
) -> (horizon_world::worldgen::overrides::WorldgenOverrides, Vec<String>,) {
    use horizon_world::worldgen::overrides::gap_worldgen;
    let (mut overrides, warnings) = value;
    // The packs the function read, in its order (lowest first): their modifier files, and the namespaces they hold
    // (the mods in, for the modifiers' load conditions).
    let packs = horizon_client::datapack::discover_with_features(world_root, resources);
    let enabled = horizon_client::datapack::enabled_ids(world_root, &packs, enabled_features);
    let mut modifiers = Vec::new();
    let mut spaces = std::collections::BTreeSet::from(["minecraft".to_owned()]);
    for pack in enabled.iter().filter_map(|id| packs.iter().find(|p| &p.id == id)) {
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
        // A target the packs don't have is the game's prepared one (`<resources>/worldgen/<bundle>.json`).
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
    (overrides, warnings)
}
