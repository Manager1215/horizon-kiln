// SPDX-License-Identifier: MIT
// horizon-gaps `worldgen`: structures whose types, placements, pool elements or processors are a mod's own code. A
// public child module of `horizon_world::worldgen::structure::start` (std and serde_json only); README.md says what
// Horizon lacks.
use serde_json::{Map, Value, json};
use std::collections::BTreeMap;
use std::sync::{Mutex, RwLock};

/// The structure types Horizon's generator reads (`StructureRegistry::new`, 3fb4c31). Any other is
/// `StructureKind::Unsupported` and never starts.
const STRUCTURE_TYPES: [&str; 18] = [
    "minecraft:jigsaw",
    "yungsapi:yung_jigsaw",
    "minecraft:buried_treasure",
    "minecraft:igloo",
    "minecraft:swamp_hut",
    "minecraft:desert_pyramid",
    "minecraft:jungle_temple",
    "minecraft:woodland_mansion",
    "minecraft:ocean_monument",
    "minecraft:ruined_portal",
    "minecraft:shipwreck",
    "minecraft:ocean_ruin",
    "minecraft:mineshaft",
    "minecraft:stronghold",
    "minecraft:fortress",
    "minecraft:end_city",
    "minecraft:nether_fossil",
    "horizon:formations",
];

/// The placements Horizon reads; any other is `Placement::Unsupported` and places nothing.
const PLACEMENTS: [&str; 3] = [
    "minecraft:random_spread",
    "minecraft:dimension_origin",
    "minecraft:concentric_rings",
];

/// The processor types Horizon reads (`Processor::decode`, 3fb4c31). Any other fails the processor list, and with it
/// every template pool that names the list: the structure doesn't generate at all.
const PROCESSORS: [&str; 31] = [
    "minecraft:nop",
    "minecraft:block_ignore",
    "minecraft:block_rot",
    "minecraft:gravity",
    "minecraft:protected_blocks",
    "minecraft:jigsaw_replacement",
    "minecraft:block_age",
    "minecraft:lava_submerged_block",
    "minecraft:blackstone_replace",
    "minecraft:capped",
    "minecraft:rule",
    "horizon:spawner_mobs",
    "horizon:pick",
    "horizon:count_cap",
    "horizon:pillar",
    "horizon:bottom_pillar",
    "horizon:close_off_fluid_sources",
    "horizon:close_off_air_sources",
    "horizon:yung_pillar",
    "horizon:stair_pillar",
    "horizon:flood_air",
    "horizon:waterlog",
    "horizon:waterlog_in_world_water",
    "horizon:mineshaft_sky_view",
    "horizon:keep_world_block",
    "lithostitched:block_swap",
    "lithostitched:apply_random",
    "lithostitched:set_block",
    "lithostitched:reference",
    "lithostitched:discard_input",
    "lithostitched:condition",
];

/// A structure library's jigsaw start rules and the `horizon:start_checks` key the game reads for each (Moog's
/// Structure Lib, Repurposed Structures and the types written after them).
const START_RULES: [(&str, &str); 3] = [
    ("valid_biome_radius_check", "biome_radius"),
    ("terrain_height_radius_check", "terrain_radius"),
    ("allowed_terrain_height_range", "terrain_range"),
];

/// Moog's Structure Lib spreads its structures 1.65 times as far apart as its files say (its advanced random
/// spread's constructor).
const MOOGS_SPREAD: (&str, f64) = ("moogs_structures:advanced_random_spread", 1.65);

/// The structure libraries' processors the game runs under a type of its own, with the mod's fields (Horizon's
/// carry-over for the content mods it ports names them so; `horizon_world::worldgen::structure::processor`).
const GAME_PROCESSORS: [(&str, &str); 8] = [
    ("repurposed_structures:pillar_processor", "horizon:pillar"),
    ("moogs_structures:pillar_processor", "horizon:pillar"),
    (
        "repurposed_structures:bottom_pillar_processor",
        "horizon:bottom_pillar",
    ),
    (
        "repurposed_structures:close_off_fluid_sources_processor",
        "horizon:close_off_fluid_sources",
    ),
    (
        "moogs_structures:close_off_fluid_sources_processor",
        "horizon:close_off_fluid_sources",
    ),
    (
        "repurposed_structures:close_off_air_sources_processor",
        "horizon:close_off_air_sources",
    ),
    (
        "repurposed_structures:waterlogging_when_replacing_water_processor",
        "horizon:waterlog_in_world_water",
    ),
    (
        "repurposed_structures:mineshaft_sky_view_processor",
        "horizon:mineshaft_sky_view",
    ),
];

/// Repurposed Structures' structure void processor: the world's block kept where the template holds a structure
/// void, as vanilla's `block_ignore` of structure voids does.
const STRUCTURE_VOID: &str = "repurposed_structures:structure_void_processor";

/// Repurposed Structures' rule tests and the game's types that run them (`rule_test` and `structure::processor`).
const RULE_TESTS: [(&str, &str); 3] = [
    (
        "repurposed_structures:matter_phase_rule_test",
        "horizon:matter_phase",
    ),
    (
        "repurposed_structures:piece_origin_axis_aligned_linear_pos_rule_test",
        "horizon:piece_origin_axis_aligned_linear_pos",
    ),
    (
        "repurposed_structures:y_value_pos_rule_test",
        "horizon:y_value",
    ),
];

/// The block rule tests the game reads (`RuleTest::from_json`, 3fb4c31).
const RULE_TEST_TYPES: [&str; 11] = [
    "minecraft:always_true",
    "minecraft:block_match",
    "minecraft:blockstate_match",
    "minecraft:tag_match",
    "minecraft:random_block_match",
    "minecraft:random_blockstate_match",
    "minecraft:height_match",
    "minecraft:not",
    "minecraft:all_of",
    "minecraft:any_of",
    "horizon:matter_phase",
];

/// The position rule tests the game reads (`PosRule::decode`, 3fb4c31).
const POS_TEST_TYPES: [&str; 5] = [
    "minecraft:always_true",
    "minecraft:linear_pos",
    "minecraft:axis_aligned_linear_pos",
    "horizon:piece_origin_axis_aligned_linear_pos",
    "horizon:y_value",
];

/// The block entity modifiers the game reads (`Modifier::decode`, 3fb4c31).
const MODIFIERS: [&str; 5] = [
    "minecraft:passthrough",
    "minecraft:clear",
    "minecraft:append_loot",
    "minecraft:append_static",
    "horizon:edit",
];

thread_local! {
    /// The packs' processor lists by id while `rewrite_bundles` runs: a pillar's list named by id is written in.
    static LISTS: std::cell::RefCell<BTreeMap<String, String>> = const { std::cell::RefCell::new(BTreeMap::new()) };
}

/// A namespace-less id read as Minecraft reads it.
fn id(raw: &str) -> String {
    if raw.contains(':') {
        raw.to_owned()
    } else {
        format!("minecraft:{raw}")
    }
}

/// How many structures, sets, pool elements and processors this module made the generator read, by what they were
/// (`"type <id>"`, `"placement <id>"`, `"element <id>"`, `"processor <id>"`): the probe a try reads in the log.
static SEEN: Mutex<BTreeMap<String, usize>> = Mutex::new(BTreeMap::new());

/// Counts one rewrite; the first of each kind is logged.
fn seen(what: String, how: &str) {
    let Ok(mut seen) = SEEN.lock() else {
        return;
    };
    let n = seen.entry(what.clone()).or_default();
    if *n == 0 {
        log::warn!("horizon-gaps worldgen: {what}: {how}");
    }
    *n += 1;
}

/// What this module did so far, by kind.
pub fn counts() -> BTreeMap<String, usize> {
    SEEN.lock().map(|s| s.clone()).unwrap_or_default()
}

/// A rule for random spread placements: `(set id, its structures, spacing, separation)` to the spacing and
/// separation the world uses, `None` to keep the set's own. A native mod sets it (Kiln answers with the Java mods'
/// own code: Sparse Structures' changes to `RandomSpreadStructurePlacement`).
pub type SpreadRule = Box<dyn Fn(&str, &[String], i32, i32) -> Option<(i32, i32)> + Send + Sync>;
static SPREAD: RwLock<Option<SpreadRule>> = RwLock::new(None);
/// The key a random spread the rule changed carries (Horizon reads no such key).
const SPREAD_DONE: &str = "horizon-gaps:spread";

/// Sets (or, with `None`, clears) the spread rule; structure sets read after it take it.
pub fn set_spread_rule(rule: Option<SpreadRule>) {
    if let Ok(mut slot) = SPREAD.write() {
        *slot = rule;
    }
}

/// A structure of a type Horizon doesn't read, with a jigsaw's fields (`start_pool`), as `minecraft:jigsaw`: the
/// structure libraries' types (Moog's, Repurposed's) and the many written after them are vanilla's jigsaw with rules
/// of their own. Their start rules go under `horizon:start_checks`, their terrain kernel under
/// `horizon:enhanced_terrain_adaptation`, which the game reads. The depth and reach are kept inside the jigsaw
/// codec's bounds (0..=20, 1..=128), which Horizon's generator refuses past. Whether it changed.
fn structure(v: &mut Value) -> bool {
    let Some(kind) = v["type"].as_str().map(id) else {
        return false;
    };
    if STRUCTURE_TYPES.contains(&kind.as_str()) || !v["start_pool"].is_string() {
        return false;
    }
    let Some(o) = v.as_object_mut() else {
        return false;
    };
    o.insert("type".into(), "minecraft:jigsaw".into());
    let mut checks = Map::new();
    for (from, to) in START_RULES {
        if let Some(n) = o.remove(from) {
            checks.insert(to.into(), n);
        }
    }
    if o.remove("cannot_spawn_in_liquid").and_then(|b| b.as_bool()) == Some(true) {
        checks.insert("liquid".into(), "top".into());
    }
    for (from, to) in [("min_y_allowed", "min_y"), ("max_y_allowed", "max_y")] {
        if let Some(n) = o.get("y_allowance").and_then(|y| y.get(from)) {
            checks.insert(to.into(), n.clone());
        }
    }
    if !checks.is_empty() && !o.contains_key("horizon:start_checks") {
        o.insert("horizon:start_checks".into(), checks.into());
    }
    if let Some(a) = o.remove("enhanced_terrain_adaptation") {
        let whole = ["kernel_size", "kernel_distance"]
            .iter()
            .all(|k| a[k].is_u64())
            && ["top", "bottom"].iter().all(|k| a[k].is_string());
        if whole && !o.contains_key("horizon:enhanced_terrain_adaptation") {
            o.insert("horizon:enhanced_terrain_adaptation".into(), a);
        }
    }
    if let Some(size) = o.get("size").and_then(Value::as_i64)
        && !(0..=20).contains(&size)
    {
        o.insert("size".into(), size.clamp(0, 20).into());
    }
    match o.get_mut("max_distance_from_center") {
        Some(Value::Number(n)) => {
            let n = n.as_i64().unwrap_or(80).clamp(1, 128);
            o.insert("max_distance_from_center".into(), n.into());
        }
        Some(Value::Object(d)) => {
            if let Some(h) = d.get("horizontal").and_then(Value::as_i64) {
                d.insert("horizontal".into(), h.clamp(1, 128).into());
            }
        }
        _ => {}
    }
    seen(format!("type {kind}"), "generated as minecraft:jigsaw");
    true
}

/// A placement of a type Horizon doesn't read, with a random spread's `spacing` and `separation` (Moog's, YUNG's,
/// Repurposed's), as `minecraft:random_spread`; its world origin distance and the other sets it keeps away from
/// under the `horizon:` keys the game reads. Then the spread rule, on every random spread. Whether it changed.
fn placement(set: &str, v: &mut Value) -> bool {
    let structures: Vec<String> = v["structures"]
        .as_array()
        .into_iter()
        .flatten()
        .filter_map(|e| Some(id(e["structure"].as_str()?)))
        .collect();
    let p = &mut v["placement"];
    let Some(kind) = p["type"].as_str().map(id) else {
        return false;
    };
    let mut changed = false;
    if !PLACEMENTS.contains(&kind.as_str())
        && p["spacing"].is_number()
        && p["separation"].is_number()
    {
        if kind == MOOGS_SPREAD.0 {
            let scaled = |k: &str| (p[k].as_f64().unwrap_or(0.) * MOOGS_SPREAD.1).round() as i64;
            let spacing = scaled("spacing").max(1);
            let separation = scaled("separation").min(spacing - 1);
            p["spacing"] = spacing.into();
            p["separation"] = separation.into();
        }
        let Some(o) = p.as_object_mut() else {
            return false;
        };
        o.insert("type".into(), "minecraft:random_spread".into());
        if let Some(d) = o.remove("min_distance_from_world_origin") {
            o.insert("horizon:min_distance_from_world_origin".into(), d);
        }
        for key in ["super_exclusion_zone", "enhanced_exclusion_zone"] {
            let Some(zone) = o.remove(key) else {
                continue;
            };
            let sets: Vec<Value> = match &zone["other_set"] {
                Value::String(s) if !s.starts_with('#') => vec![s.clone().into()],
                Value::Array(a) => a
                    .iter()
                    .filter(|s| s.as_str().is_some_and(|s| !s.starts_with('#')))
                    .cloned()
                    .collect(),
                _ => Vec::new(),
            };
            if !sets.is_empty() && !o.contains_key("horizon:exclusion_zone") {
                o.insert(
                    "horizon:exclusion_zone".into(),
                    json!({"other_sets": sets, "chunk_count": zone["chunk_count"]}),
                );
            }
        }
        seen(
            format!("placement {kind}"),
            "placed as minecraft:random_spread",
        );
        changed = true;
    }
    // The rule is asked once per set: the files it changed carry `horizon-gaps:spread`, and a second pass over
    // them doesn't ask it again.
    if p["type"].as_str().map(id).as_deref() == Some("minecraft:random_spread")
        && p.get(SPREAD_DONE).is_none()
        && let (Some(spacing), Some(separation)) = (p["spacing"].as_i64(), p["separation"].as_i64())
        && let Ok(rule) = SPREAD.read()
        && let Some(rule) = rule.as_ref()
        && let Some((to_spacing, to_separation)) =
            rule(set, &structures, spacing as i32, separation as i32)
        && (to_spacing as i64, to_separation as i64) != (spacing, separation)
    {
        // RandomSpreadStructurePlacement's codec: both in 0..=4096, the separation below the spacing.
        let to_spacing = to_spacing.clamp(1, 4096);
        p["spacing"] = to_spacing.into();
        p["separation"] = to_separation.clamp(0, to_spacing - 1).into();
        p[SPREAD_DONE] = true.into();
        seen(
            "spread rule".into(),
            "changed a random spread's spacing and separation",
        );
        changed = true;
    }
    changed
}

/// A pool element of a type Horizon doesn't read that is a single element underneath (Moog's versioned single
/// element and the like: an `element_type` ending in `single_pool_element` or `single_element`, with a
/// `location`) as `minecraft:single_pool_element`, in a pool's elements and in list elements. Whether it changed.
fn element(e: &mut Value) -> bool {
    let mut changed = false;
    if let Some(list) = e["elements"].as_array_mut() {
        for inner in list {
            changed |= element(inner);
        }
    }
    if e["processors"].is_object() || e["processors"].is_array() {
        changed |= processors(&mut e["processors"]);
    }
    let Some(kind) = e["element_type"].as_str().map(id) else {
        return changed;
    };
    // Lithostitched's delegating element with a `forced_count` (RPG Stash's stash in every village): Horizon places
    // its delegate but drops the count; its `guaranteed` element is that count, tried first (D-342).
    if kind == "lithostitched:delegating"
        && let Some(n) = e["forced_count"].as_i64().filter(|n| *n > 0)
        && let Some(o) = e.as_object_mut()
    {
        o.remove("forced_count");
        o.insert("element_type".into(), "lithostitched:guaranteed".into());
        o.insert("count".into(), n.into());
        seen(
            "element lithostitched:delegating with a forced count".into(),
            "placed as lithostitched:guaranteed of that count",
        );
        return true;
    }
    let read = [
        "minecraft:single_pool_element",
        "minecraft:legacy_single_pool_element",
        "yungsapi:yung_single_element",
    ];
    if !read.contains(&kind.as_str())
        && (kind.ends_with("single_pool_element") || kind.ends_with("single_element"))
        && e["location"].is_string()
    {
        e["element_type"] = "minecraft:single_pool_element".into();
        seen(
            format!("element {kind}"),
            "placed as minecraft:single_pool_element",
        );
        changed = true;
    }
    changed
}

/// A template pool's elements (`elements[].element`), rewritten by `element`. Whether it changed.
fn pool(v: &mut Value) -> bool {
    let mut changed = false;
    for entry in v["elements"].as_array_mut().into_iter().flatten() {
        changed |= element(&mut entry["element"]);
    }
    changed
}

/// One file of a bundle rewritten by `f`, as text; `None` when it isn't JSON or `f` changed nothing.
fn rewritten(json: &str, f: impl FnOnce(&mut Value) -> bool) -> Option<String> {
    let mut v: Value = serde_json::from_str(json).ok()?;
    f(&mut v).then(|| v.to_string())
}

/// The structures, structure sets and template pools of the world's packs, with what Horizon doesn't read rewritten
/// as what it does (`structure`, `placement`, `pool`); `None` when nothing needed it.
#[allow(clippy::type_complexity)]
pub fn rewrite(
    structures: &BTreeMap<String, String>,
    sets: &BTreeMap<String, String>,
    pools: &BTreeMap<String, String>,
) -> Option<(
    BTreeMap<String, String>,
    BTreeMap<String, String>,
    BTreeMap<String, String>,
)> {
    let mut changed = false;
    let mut each = |map: &BTreeMap<String, String>, f: &dyn Fn(&str, &mut Value) -> bool| {
        map.iter()
            .map(|(k, json)| match rewritten(json, |v| f(k, v)) {
                Some(new) => {
                    changed = true;
                    (k.clone(), new)
                }
                None => (k.clone(), json.clone()),
            })
            .collect::<BTreeMap<_, _>>()
    };
    let structures = each(structures, &|_, v| structure(v));
    let sets = each(sets, &|k, v| placement(k, v));
    let pools = each(pools, &|_, v| pool(v));
    changed.then_some((structures, sets, pools))
}

/// A processor list (`{"processors": [...]}` or a bare list: a list file, or one written inline in a pool element)
/// as the game runs it (`carry`): the structure libraries' processors and rule tests the game has a type of its own
/// for are given that type, the rest of a mod's code becomes `minecraft:nop`. Horizon refuses a list holding one it
/// doesn't read, and with it every pool that names the list, so the structure wouldn't generate at all. Whether it
/// changed.
fn processors(list: &mut Value) -> bool {
    carry(list, 0)
}

/// `processors` for a list `depth` pillars deep: a pillar's own list (`pillar_processor_list`, which Repurposed's
/// often names as the list the pillar is in) is written in once, and the pillars inside that copy lose theirs, as
/// Horizon's carry-over does: a list naming itself would nest past the game's limit and fail.
fn carry(list: &mut Value, depth: usize) -> bool {
    let list = match list {
        Value::Array(a) => a,
        Value::Object(o) => match o.get_mut("processors") {
            Some(Value::Array(a)) => a,
            _ => return false,
        },
        _ => return false,
    };
    let mut changed = false;
    for p in list {
        changed |= rule_tests(p);
        let kind = p["processor_type"].as_str().map(id).unwrap_or_default();
        if let Some((_, to)) = GAME_PROCESSORS.iter().find(|(from, _)| *from == kind) {
            p["processor_type"] = (*to).into();
            if to.ends_with("pillar") {
                pillar_list(p, depth);
            }
            seen(format!("processor {kind}"), &format!("run as {to}"));
            changed = true;
            continue;
        }
        if kind == STRUCTURE_VOID {
            *p = json!({"processor_type": "minecraft:block_ignore", "blocks": ["minecraft:structure_void"]});
            seen(
                format!("processor {kind}"),
                "run as minecraft:block_ignore of structure voids",
            );
            changed = true;
            continue;
        }
        if kind == "minecraft:rule" {
            changed |= known_rules(p);
        }
        // A capped processor runs one inside it: carried the same way.
        if kind == "minecraft:capped" && p["delegate"].is_object() {
            changed |= carry_one(&mut p["delegate"], depth);
        }
        // Lithostitched's processors hold processors too (D-342): a condition's `then` and `else` (one or a list), an
        // `apply_random`'s lists written inline. The game refuses the whole list for one of a mod's code in there
        // (CTOV's `modular_compat` inside a condition: its villages' town centres never generated).
        if kind == "lithostitched:condition" {
            for key in ["then", "else"] {
                if p.get(key).is_some_and(|v| v.is_object() || v.is_array()) {
                    changed |= carry_one(&mut p[key], depth);
                }
            }
        }
        if kind == "lithostitched:apply_random"
            && let Some(lists) = p.get_mut("processor_lists").and_then(Value::as_array_mut)
        {
            for entry in lists {
                let inline = if entry.get("data").is_some() { &mut entry["data"] } else { entry };
                if inline.is_object() || inline.is_array() {
                    changed |= carry_one(inline, depth);
                }
            }
        }
        if kind == "lithostitched:set_block" {
            changed |= state_provider(&mut p["state_provider"]);
        }
        if unread_processor(p) {
            *p = json!({"processor_type": "minecraft:nop"});
            changed = true;
        }
    }
    changed
}

/// One processor, or a list of them, carried as `carry` carries a list.
fn carry_one(v: &mut Value, depth: usize) -> bool {
    if v.get("processor_type").is_some() {
        let mut one = Value::Array(vec![v.take()]);
        let changed = carry(&mut one, depth);
        *v = one[0].take();
        changed
    } else {
        carry(v, depth)
    }
}

/// The state providers of 26.3's names (`minecraft:simple`, `minecraft:weighted`: CTOV's `set_block`s) under the
/// names Horizon's `set_block` reads (`simple_state_provider`, `weighted_state_provider`); it refuses the list
/// otherwise ("set_block state_provider"). Whether it changed.
fn state_provider(provider: &mut Value) -> bool {
    let Some(kind) = provider["type"].as_str().map(id) else {
        return false;
    };
    let to = match kind.as_str() {
        "minecraft:simple" => "minecraft:simple_state_provider",
        "minecraft:weighted" => "minecraft:weighted_state_provider",
        _ => return false,
    };
    provider["type"] = to.into();
    seen(
        format!("state provider {kind}"),
        &format!("read as {to}"),
    );
    true
}

/// A pillar's `pillar_processor_list` at `depth`: a list of the packs named by id written in and carried, an inline
/// one carried; inside a pillar's list, taken out.
fn pillar_list(p: &mut Value, depth: usize) {
    let Some(o) = p.as_object_mut() else {
        return;
    };
    let Some(mut list) = o.remove("pillar_processor_list") else {
        return;
    };
    if depth > 0 {
        return;
    }
    if let Value::String(name) = &list {
        if name == "minecraft:empty" {
            return;
        }
        let found = LISTS.with(|l| l.borrow().get(&id(name)).cloned());
        match found.and_then(|json| serde_json::from_str::<Value>(&json).ok()) {
            Some(v) => list = v,
            // Not the packs': a list of the game's, which it resolves by name.
            None => {
                o.insert("pillar_processor_list".into(), list);
                return;
            }
        }
    }
    carry(&mut list, depth + 1);
    o.insert("pillar_processor_list".into(), list);
}

/// Renames, anywhere in a processor, the rule tests written in Java that the game runs under a type of its own
/// (`RULE_TESTS`): without it a rule holding one fails its list (Repurposed's mineshafts, which never generated).
/// Whether it changed.
fn rule_tests(v: &mut Value) -> bool {
    match v {
        Value::Object(o) => {
            let mut changed = false;
            if let Some(Value::String(t)) = o.get_mut("predicate_type")
                && let Some((from, to)) = RULE_TESTS.iter().find(|(from, _)| id(t) == *from)
            {
                seen(format!("rule test {from}"), &format!("run as {to}"));
                *t = (*to).to_owned();
                changed = true;
            }
            o.values_mut().fold(changed, |c, x| rule_tests(x) | c)
        }
        Value::Array(a) => a.iter_mut().fold(false, |c, x| rule_tests(x) | c),
        _ => false,
    }
}

/// A `minecraft:rule` processor without its rules that hold a rule test, position test or block entity modifier of
/// a type the game doesn't read (a mod's code): the game refuses the whole list for one. Those rules don't act; the
/// others do. Whether it changed.
fn known_rules(p: &mut Value) -> bool {
    let Some(rules) = p.get_mut("rules").and_then(Value::as_array_mut) else {
        return false;
    };
    let before = rules.len();
    rules.retain(|rule| {
        let tests = ["input_predicate", "location_predicate"].iter().all(|k| {
            rule.get(*k)
                .is_none_or(|t| known_tests(t, &RULE_TEST_TYPES))
        });
        let position = rule
            .get("position_predicate")
            .is_none_or(|t| known_tests(t, &POS_TEST_TYPES));
        let modifier = rule.get("block_entity_modifier").is_none_or(|m| {
            m["type"]
                .as_str()
                .is_some_and(|t| MODIFIERS.contains(&id(t).as_str()))
        });
        if !(tests && position && modifier) {
            seen(
                "rule of a mod's code".into(),
                "a rule test of a mod's own type: that rule left out",
            );
        }
        tests && position && modifier
    });
    rules.len() != before
}

/// Whether every `predicate_type` in a test (its own and those it holds: `not`, `all_of`, `any_of`) is in `known`.
fn known_tests(v: &Value, known: &[&str]) -> bool {
    match v {
        Value::Object(o) => {
            o.get("predicate_type")
                .and_then(Value::as_str)
                .is_none_or(|t| known.contains(&id(t).as_str()))
                && o.values().all(|x| known_tests(x, known))
        }
        Value::Array(a) => a.iter().all(|x| known_tests(x, known)),
        _ => true,
    }
}

/// The world's packs' worldgen bundles (`structures`, `structure_sets`, `template_pools`, `processor_lists`,
/// `densities` and the `settings`' noise routers: what `get` gives for each, id to file) rewritten by `rewrite`,
/// `processors` and `density`: the files that changed, as
/// (bundle, id, file). Horizon's own prepared bundles have only types it reads, so the packs' are all there is to do.
pub fn rewrite_bundles(
    get: &dyn Fn(&str) -> BTreeMap<String, String>,
) -> Vec<(&'static str, String, String)> {
    let lists = get("processor_lists");
    LISTS.with(|l| *l.borrow_mut() = lists.clone());
    let out = rewrite_all(get, lists);
    LISTS.with(|l| l.borrow_mut().clear());
    out
}

/// `rewrite_bundles` with the packs' processor lists at hand (`LISTS`, for the pillars' lists).
fn rewrite_all(
    get: &dyn Fn(&str) -> BTreeMap<String, String>,
    lists: BTreeMap<String, String>,
) -> Vec<(&'static str, String, String)> {
    let (structures, sets, pools) = (
        get("structures"),
        get("structure_sets"),
        get("template_pools"),
    );
    let mut out = Vec::new();
    if let Some((new_structures, new_sets, new_pools)) = rewrite(&structures, &sets, &pools) {
        for (bundle, old, new) in [
            ("structures", &structures, new_structures),
            ("structure_sets", &sets, new_sets),
            ("template_pools", &pools, new_pools),
        ] {
            for (k, json) in new {
                if old.get(&k) != Some(&json) {
                    out.push((bundle, k, json));
                }
            }
        }
    }
    for (k, json) in lists {
        if let Some(new) = rewritten(&json, processors) {
            out.push(("processor_lists", k, new));
        }
    }
    for (k, json) in get("densities") {
        if let Some(new) = rewritten(&json, density) {
            out.push(("densities", k, new));
        }
    }
    for (k, json) in get("settings") {
        if let Some(new) = rewritten(&json, |v| {
            let router = v.get_mut("noise_router").is_some_and(density);
            default_states(v) | router
        }) {
            out.push(("settings", k, new));
        }
    }
    out
}

/// A density function (a file, or one written inline in another or in a noise router) with each node of a mod's own
/// type (Lithostitched's `fast_noise` and `cellular`, say: Java code) replaced by the constant 0: Horizon refuses an
/// unknown density type, and with it the whole world's generator, so a mod that ships one wouldn't load a world at
/// all. What the node gave is gone (a region noise of 0: every point in one region). Whether it changed.
fn density(v: &mut Value) -> bool {
    match v {
        Value::Object(o) => {
            if let Some(kind) = o.get("type").and_then(Value::as_str).map(id)
                && !kind.starts_with("minecraft:")
            {
                seen(
                    format!("density {kind}"),
                    "a mod's code: the constant 0 instead",
                );
                *v = json!(0.0);
                return true;
            }
            let mut changed = false;
            for child in o.values_mut() {
                changed |= density(child);
            }
            changed
        }
        Value::Array(a) => {
            let mut changed = false;
            for child in a {
                changed |= density(child);
            }
            changed
        }
        _ => false,
    }
}

/// A noise settings file's `default_block` and `default_fluid` written in 26.3's block state form (`{"id": ...,
/// "properties": {...}}`, Incendium's) as the `{"Name": ..., "Properties": {...}}` Horizon's generator reads: it
/// reads only that form there, and refuses the dimension otherwise ("invalid generator resources: block state": the
/// Nether didn't open). Whether it changed.
fn default_states(settings: &mut Value) -> bool {
    let mut changed = false;
    for key in ["default_block", "default_fluid"] {
        let Some(o) = settings.get_mut(key).and_then(Value::as_object_mut) else {
            continue;
        };
        if o.contains_key("Name") || !o.get("id").is_some_and(Value::is_string) {
            continue;
        }
        let name = o.remove("id").unwrap_or_default();
        o.insert("Name".into(), name);
        if let Some(p) = o.remove("properties") {
            o.insert("Properties".into(), p);
        }
        seen(
            format!("settings {key}"),
            "26.3's block state form read as Name and Properties",
        );
        changed = true;
    }
    changed
}

/// Whether a processor is of a type Horizon doesn't read: a mod's code. Counted, the first of each type logged.
pub fn unread_processor(value: &Value) -> bool {
    let Some(kind) = value["processor_type"].as_str().map(id) else {
        return false;
    };
    if PROCESSORS.contains(&kind.as_str()) {
        return false;
    }
    seen(
        format!("processor {kind}"),
        "a mod's code: its pieces are placed without it",
    );
    true
}

/// Where Lithostitched's worldgen modifiers are in a pack: `data/<namespace>/lithostitched/worldgen_modifier/`.
pub const MODIFIER_FOLDER: &str = "lithostitched/worldgen_modifier";

/// The id of a pack file that is a Lithostitched worldgen modifier (`data/<ns>/lithostitched/worldgen_modifier/<path>.json`
/// is `<ns>:<path>`), `None` for any other file.
pub fn modifier_id(file: &str) -> Option<String> {
    let (ns, rest) = file.strip_prefix("data/")?.split_once('/')?;
    let path = rest
        .strip_prefix(MODIFIER_FOLDER)?
        .strip_prefix('/')?
        .strip_suffix(".json")?;
    Some(format!("{ns}:{path}"))
}

/// Lithostitched's modifiers that add entries to another file, which this module applies: the modifier's type, the
/// keys its targets may be under (a list or one id), the bundle they are in, the key of its entries, and the key of
/// the target file they are appended to.
const ADDITIONS: [(&str, [&str; 2], &str, &str, &str); 3] = [
    (
        "lithostitched:add_template_pool_elements",
        ["template_pools", "template_pool"],
        "template_pools",
        "elements",
        "elements",
    ),
    (
        "lithostitched:add_processor_list_processors",
        ["processor_lists", "processor_list"],
        "processor_lists",
        "processors",
        "processors",
    ),
    (
        "lithostitched:add_structure_set_entries",
        ["structure_sets", "structure_set"],
        "structure_sets",
        "entries",
        "structures",
    ),
];

/// A modifier's `priority` when it has none: Lithostitched applies lower priorities first.
const DEFAULT_PRIORITY: i64 = 1000;

/// Whether a modifier's load conditions pass, with `loaded` saying which mods are in: Fabric's
/// (`fabric:load_conditions`, which Lithostitched reads on Fabric) if it has them, else NeoForge's
/// (`neoforge:conditions`); none, it loads. A condition of a type neither loader has (a mod's own, read from its
/// config: Waystones' `force_spawn_in_villages`) doesn't pass: its code isn't here to say.
fn loads(v: &Value, loaded: &dyn Fn(&str) -> bool) -> bool {
    fn fabric(c: &Value, loaded: &dyn Fn(&str) -> bool) -> bool {
        let ids = || c["values"].as_array().into_iter().flatten().filter_map(Value::as_str);
        let conditions = || c["values"].as_array().into_iter().flatten();
        match c["condition"].as_str() {
            Some("fabric:true") => true,
            Some("fabric:all_mods_loaded") => ids().all(loaded),
            Some("fabric:any_mods_loaded") => ids().any(loaded),
            Some("fabric:not") => !fabric(&c["value"], loaded),
            Some("fabric:and") => conditions().all(|c| fabric(c, loaded)),
            Some("fabric:or") => conditions().any(|c| fabric(c, loaded)),
            _ => false,
        }
    }
    fn neoforge(c: &Value, loaded: &dyn Fn(&str) -> bool) -> bool {
        let conditions = || c["values"].as_array().into_iter().flatten();
        match c["type"].as_str() {
            Some("neoforge:true") => true,
            Some("neoforge:false") => false,
            Some("neoforge:mod_loaded") => c["modid"].as_str().is_some_and(loaded),
            Some("neoforge:not") => !neoforge(&c["value"], loaded),
            Some("neoforge:and") => conditions().all(|c| neoforge(c, loaded)),
            Some("neoforge:or") => conditions().any(|c| neoforge(c, loaded)),
            _ => false,
        }
    }
    match (&v["fabric:load_conditions"], &v["neoforge:conditions"]) {
        (Value::Null, Value::Null) => true,
        (Value::Array(a), _) => a.iter().all(|c| fabric(c, loaded)),
        (c @ Value::Object(_), _) => fabric(c, loaded),
        (Value::Null, Value::Array(a)) => a.iter().all(|c| neoforge(c, loaded)),
        _ => false,
    }
}

/// Lithostitched's worldgen modifiers (`modifiers`: id and file, lowest pack first, each pack in its file order) that
/// add to pools, processor lists and structure sets (`add_template_pool_elements`, `add_processor_list_processors`,
/// `add_structure_set_entries`), applied as Lithostitched applies them at a server's start: their entries appended to
/// each target named, by `priority` (lower first, 1000 when none), then in pack and file order, a modifier whose load
/// conditions fail (`loaded` says which mods are in) left out. Horizon builds the game's registries itself, and its
/// own carry-over applies these only to the content mods it ports, so a world's packs' modifiers never ran: a mod's
/// houses never joined vanilla's villages. `file` gives a target as the generator would read it (the packs' file over
/// the game's prepared one); a target neither has is skipped, as Lithostitched skips it. The other modifier types
/// (biomes, features, density functions, pool aliases) are counted and left: what they change is built in Rust from
/// data the hook doesn't see. Returns the targets that changed, as (bundle, id, file).
pub fn apply_modifiers(
    modifiers: &[(String, String)],
    loaded: &dyn Fn(&str) -> bool,
    file: &dyn Fn(&str, &str) -> Option<String>,
) -> Vec<(&'static str, String, String)> {
    let mut ordered: Vec<(i64, usize, &str, Value)> = Vec::new();
    for (n, (name, json)) in modifiers.iter().enumerate() {
        let Ok(v) = serde_json::from_str::<Value>(json) else {
            continue;
        };
        let kind = v["type"].as_str().map(id).unwrap_or_default();
        if !ADDITIONS.iter().any(|a| a.0 == kind) {
            seen(
                format!("modifier {kind}"),
                "a modifier of what Horizon builds itself: not applied",
            );
            continue;
        }
        if !loads(&v, loaded) {
            seen(
                "modifier with conditions that fail".into(),
                &format!("{name} (and others) not applied: its load conditions fail"),
            );
            continue;
        }
        let priority = v["priority"].as_i64().unwrap_or(DEFAULT_PRIORITY);
        ordered.push((priority, n, name.as_str(), v));
    }
    ordered.sort_by_key(|(priority, n, _, _)| (*priority, *n));
    let mut changed: BTreeMap<(&'static str, String), Value> = BTreeMap::new();
    let mut order: Vec<(&'static str, String)> = Vec::new();
    for (_, _, name, v) in ordered {
        let kind = v["type"].as_str().map(id).unwrap_or_default();
        let Some((_, keys, bundle, from, to)) = ADDITIONS.iter().find(|a| a.0 == kind) else {
            continue;
        };
        let targets: Vec<String> = match keys.iter().map(|k| &v[*k]).find(|t| !t.is_null()) {
            Some(Value::String(s)) => vec![s.clone()],
            Some(Value::Array(a)) => a.iter().filter_map(|s| s.as_str().map(str::to_owned)).collect(),
            _ => Vec::new(),
        };
        let Some(entries) = v[*from].as_array() else {
            continue;
        };
        for target in targets {
            // A tag of pools or lists: the game has none (its registries' tags of them are Lithostitched's own).
            if target.starts_with('#') {
                seen(
                    format!("modifier {kind} to a tag"),
                    &format!("{name}: {target} is a tag, which the game has none of: not applied"),
                );
                continue;
            }
            let target = id(&target);
            let key = (*bundle, target.clone());
            if !changed.contains_key(&key) {
                let Some(base) = file(bundle, &target)
                    .and_then(|json| serde_json::from_str::<Value>(&json).ok())
                else {
                    seen(
                        format!("modifier {kind} to a missing target"),
                        &format!("{name}: {target} isn't in the game or the packs: skipped"),
                    );
                    continue;
                };
                changed.insert(key.clone(), base);
                order.push(key.clone());
            }
            let Some(target_file) = changed.get_mut(&key) else {
                continue;
            };
            // A processor list may be a bare list.
            let list = match target_file {
                Value::Array(a) => Some(a),
                Value::Object(o) => match o.entry(*to).or_insert_with(|| Value::Array(Vec::new())) {
                    Value::Array(a) => Some(a),
                    _ => None,
                },
                _ => None,
            };
            let Some(list) = list else {
                continue;
            };
            list.extend(entries.iter().cloned());
            seen(
                format!("modifier {kind} to {target}"),
                &format!("{name}'s {} entries added (and any other modifier's after it)", entries.len()),
            );
        }
    }
    order
        .into_iter()
        .filter_map(|key| {
            let v = changed.remove(&key)?;
            Some((key.0, key.1, v.to_string()))
        })
        .collect()
}

#[cfg(test)]
mod tests {
    use super::*;

    fn one(json: Value) -> BTreeMap<String, String> {
        BTreeMap::from([("m:a".to_owned(), json.to_string())])
    }

    fn get(map: &BTreeMap<String, String>) -> Value {
        serde_json::from_str(&map["m:a"]).unwrap()
    }

    #[test]
    fn a_mods_jigsaw_type_becomes_vanillas_with_its_start_rules() {
        let structures = one(json!({
            "type": "moogs_structures:moogs_structures_generic_jigsaw_structure",
            "start_pool": "mes:start", "size": 30, "biomes": "#mes:end",
            "terrain_height_radius_check": 1, "allowed_terrain_height_range": 3,
            "y_allowance": {"min_y_allowed": 45}, "cannot_spawn_in_liquid": true,
            "enhanced_terrain_adaptation": {"type": "yungsapi:custom", "kernel_size": 24,
                "kernel_distance": 24, "top": "carve", "bottom": "none"},
            "max_distance_from_center": 200,
        }));
        let (s, _, _) = rewrite(&structures, &BTreeMap::new(), &BTreeMap::new()).unwrap();
        let v = get(&s);
        assert_eq!(v["type"], "minecraft:jigsaw");
        assert_eq!(
            v["horizon:start_checks"],
            json!({"terrain_radius": 1, "terrain_range": 3, "liquid": "top", "min_y": 45})
        );
        assert_eq!(v["horizon:enhanced_terrain_adaptation"]["kernel_size"], 24);
        assert_eq!(
            (v["size"].as_i64(), v["max_distance_from_center"].as_i64()),
            (Some(20), Some(128))
        );
        assert!(
            counts()
                .contains_key("type moogs_structures:moogs_structures_generic_jigsaw_structure")
        );
    }

    #[test]
    fn horizons_own_types_and_a_type_without_a_pool_stay() {
        let structures = BTreeMap::from([
            (
                "m:a".to_owned(),
                json!({"type": "jigsaw", "start_pool": "m:p"}).to_string(),
            ),
            (
                "m:b".to_owned(),
                json!({"type": "m:tower", "biomes": []}).to_string(),
            ),
        ]);
        assert!(rewrite(&structures, &BTreeMap::new(), &BTreeMap::new()).is_none());
    }

    #[test]
    fn a_mods_spread_becomes_random_spread_and_moogs_is_wider() {
        let sets = BTreeMap::from([
            (
                "m:a".to_owned(),
                json!({"structures": [{"structure": "m:a"}], "placement": {"type": "yungsapi:enhanced_random_spread",
                    "salt": 3, "spacing": 24, "separation": 16, "min_distance_from_world_origin": 500}})
                .to_string(),
            ),
            (
                "m:b".to_owned(),
                json!({"structures": [], "placement": {"type": "moogs_structures:advanced_random_spread",
                    "spacing": 20, "separation": 10, "super_exclusion_zone": {"other_set": "m:a", "chunk_count": 4}}})
                .to_string(),
            ),
        ]);
        let (_, s, _) = rewrite(&BTreeMap::new(), &sets, &BTreeMap::new()).unwrap();
        let a: Value = serde_json::from_str(&s["m:a"]).unwrap();
        assert_eq!(a["placement"]["type"], "minecraft:random_spread");
        assert_eq!(
            a["placement"]["horizon:min_distance_from_world_origin"],
            500
        );
        assert_eq!(
            (
                a["placement"]["spacing"].as_i64(),
                a["placement"]["salt"].as_i64()
            ),
            (Some(24), Some(3))
        );
        let b: Value = serde_json::from_str(&s["m:b"]).unwrap();
        assert_eq!(
            (
                b["placement"]["spacing"].as_i64(),
                b["placement"]["separation"].as_i64()
            ),
            (Some(33), Some(17))
        );
        assert_eq!(
            b["placement"]["horizon:exclusion_zone"]["other_sets"],
            json!(["m:a"])
        );
    }

    #[test]
    fn the_spread_rule_changes_random_spreads() {
        set_spread_rule(Some(Box::new(|set, structures, spacing, separation| {
            (set == "m:a" && structures == ["minecraft:village_plains"])
                .then_some((spacing * 2, separation * 2))
        })));
        let sets = BTreeMap::from([(
            "m:a".to_owned(),
            json!({"structures": [{"structure": "village_plains"}],
                "placement": {"type": "minecraft:random_spread", "spacing": 34, "separation": 8}})
            .to_string(),
        )]);
        let (_, s, _) = rewrite(&BTreeMap::new(), &sets, &BTreeMap::new()).unwrap();
        let again = rewrite(&BTreeMap::new(), &s, &BTreeMap::new());
        set_spread_rule(None);
        let a: Value = serde_json::from_str(&s["m:a"]).unwrap();
        assert_eq!(
            (
                a["placement"]["spacing"].as_i64(),
                a["placement"]["separation"].as_i64()
            ),
            (Some(68), Some(16))
        );
        assert!(
            again.is_none(),
            "a set the rule changed isn't changed twice"
        );
    }

    #[test]
    fn a_mods_single_elements_become_vanillas_in_lists_too() {
        let pools = one(json!({"elements": [
            {"weight": 1, "element": {"element_type": "moogs_structures:versioned_single_pool_element",
                "location": "m:a", "processors": "minecraft:empty", "projection": "rigid"}},
            {"weight": 1, "element": {"element_type": "minecraft:list_pool_element", "elements": [
                {"element_type": "m:fancy_single_element", "location": "m:b"}]}},
            {"weight": 1, "element": {"element_type": "minecraft:feature_pool_element", "feature": "m:f"}},
        ]}));
        let (_, _, p) = rewrite(&BTreeMap::new(), &BTreeMap::new(), &pools).unwrap();
        let v = get(&p);
        assert_eq!(
            v["elements"][0]["element"]["element_type"],
            "minecraft:single_pool_element"
        );
        assert_eq!(
            v["elements"][1]["element"]["elements"][0]["element_type"],
            "minecraft:single_pool_element"
        );
        assert_eq!(
            v["elements"][2]["element"]["element_type"],
            "minecraft:feature_pool_element"
        );
    }

    #[test]
    fn the_packs_bundles_come_back_with_what_changed() {
        let files = BTreeMap::from([
            (
                "structures",
                one(json!({"type": "m:village", "start_pool": "m:p"})),
            ),
            (
                "structure_sets",
                one(
                    json!({"structures": [], "placement": {"type": "minecraft:random_spread",
                "spacing": 9, "separation": 2}}),
                ),
            ),
            (
                "template_pools",
                one(
                    json!({"elements": [{"element": {"element_type": "minecraft:single_pool_element",
                "location": "m:a", "processors": {"processors": [{"processor_type": "m:pillar"}]}}}]}),
                ),
            ),
            (
                "processor_lists",
                one(
                    json!({"processors": [{"processor_type": "minecraft:rule", "rules": []},
                {"processor_type": "m:waterlog"}]}),
                ),
            ),
        ]);
        let changed = rewrite_bundles(&|b| files.get(b).cloned().unwrap_or_default());
        let bundles: Vec<&str> = changed.iter().map(|(b, ..)| *b).collect();
        assert_eq!(
            bundles,
            ["structures", "template_pools", "processor_lists"],
            "the set needed nothing"
        );
        let list: Value = serde_json::from_str(&changed[2].2).unwrap();
        assert_eq!(list["processors"][0]["processor_type"], "minecraft:rule");
        assert_eq!(
            list["processors"][1],
            json!({"processor_type": "minecraft:nop"})
        );
        let pool: Value = serde_json::from_str(&changed[1].2).unwrap();
        assert_eq!(
            pool["elements"][0]["element"]["processors"]["processors"][0]["processor_type"],
            "minecraft:nop"
        );
    }

    #[test]
    fn a_mods_density_types_become_zero_in_files_and_routers() {
        let files = BTreeMap::from([
            (
                "densities",
                one(
                    json!({"type": "minecraft:mul", "left": 0.5, "right": {"type": "minecraft:add",
                "left": 1, "right": {"type": "lithostitched:fast_noise", "config": "lithostitched:region/overworld"}}}),
                ),
            ),
            (
                "settings",
                one(
                    json!({"sea_level": 63, "noise_router": {"barrier": {"type": "lithostitched:cellular"},
                "fluid_level_floodedness": "minecraft:overworld/caves/entrances"}, "surface_rule": {"type": "m:rule"}}),
                ),
            ),
        ]);
        let changed = rewrite_bundles(&|b| files.get(b).cloned().unwrap_or_default());
        let bundles: Vec<&str> = changed.iter().map(|(b, ..)| *b).collect();
        assert_eq!(bundles, ["densities", "settings"]);
        let f: Value = serde_json::from_str(&changed[0].2).unwrap();
        assert_eq!(f["right"]["right"], json!(0.0));
        assert_eq!(f["right"]["type"], "minecraft:add");
        let s: Value = serde_json::from_str(&changed[1].2).unwrap();
        assert_eq!(s["noise_router"]["barrier"], json!(0.0));
        assert_eq!(
            s["surface_rule"]["type"], "m:rule",
            "only the noise router is a density function"
        );
        assert!(counts().contains_key("density lithostitched:fast_noise"));
        assert!(
            rewrite_bundles(&|b| if b == "densities" {
                one(json!({"type": "minecraft:noise", "noise": "x"}))
            } else {
                BTreeMap::new()
            })
            .is_empty()
        );
    }

    #[test]
    fn settings_default_states_in_26_3s_form_are_read_as_name_and_properties() {
        let files = BTreeMap::from([(
            "settings",
            one(json!({"default_block": {"id": "minecraft:netherrack"},
            "default_fluid": {"id": "minecraft:lava", "properties": {"level": "0"}}})),
        )]);
        let changed = rewrite_bundles(&|b| files.get(b).cloned().unwrap_or_default());
        let s: Value = serde_json::from_str(&changed[0].2).unwrap();
        assert_eq!(s["default_block"], json!({"Name": "minecraft:netherrack"}));
        assert_eq!(
            s["default_fluid"],
            json!({"Name": "minecraft:lava", "Properties": {"level": "0"}})
        );
        let vanilla = one(json!({"default_block": {"Name": "minecraft:stone"}}));
        assert!(
            rewrite_bundles(&|b| if b == "settings" {
                vanilla.clone()
            } else {
                BTreeMap::new()
            })
            .is_empty()
        );
    }

    #[test]
    fn repurposed_rule_tests_and_processors_run_as_the_games() {
        // Repurposed's mineshaft list: a rule with its matter phase test, then its own processors.
        let lists = BTreeMap::from([
            (
                "rs:mineshafts/birch_misc".to_owned(),
                json!({"processors": [
                    {"processor_type": "minecraft:rule", "rules": [
                        {"input_predicate": {"predicate_type": "minecraft:always_true"},
                         "location_predicate": {"predicate_type": "repurposed_structures:matter_phase_rule_test",
                             "phase_to_test_for": "AIR_RAIL_OR_CHAIN"},
                         "output_state": {"Name": "minecraft:structure_void"}},
                        {"input_predicate": {"predicate_type": "minecraft:not",
                             "predicate": {"predicate_type": "m:own_test"}},
                         "location_predicate": {"predicate_type": "minecraft:always_true"},
                         "output_state": {"Name": "minecraft:air"}},
                        {"input_predicate": {"predicate_type": "minecraft:always_true"},
                         "location_predicate": {"predicate_type": "minecraft:always_true"},
                         "position_predicate": {"predicate_type":
                             "repurposed_structures:y_value_pos_rule_test", "min_y_value": 0, "max_y_value": 9},
                         "output_state": {"Name": "minecraft:stone"}}]},
                    {"processor_type": "repurposed_structures:mineshaft_sky_view_processor"},
                    {"processor_type": "repurposed_structures:structure_void_processor"},
                    {"processor_type": "minecraft:capped", "limit": 2,
                     "delegate": {"processor_type": "repurposed_structures:waterlogging_when_replacing_water_processor"}},
                    {"processor_type": "repurposed_structures:pillar_processor", "direction": "down",
                     "pillar_processor_list": "rs:mineshafts/birch_misc"}]})
                .to_string(),
            ),
        ]);
        let changed = rewrite_bundles(&|b| match b {
            "processor_lists" => lists.clone(),
            _ => BTreeMap::new(),
        });
        let list: Value = serde_json::from_str(&changed[0].2).unwrap();
        let p = &list["processors"];
        let rules = p[0]["rules"].as_array().unwrap();
        assert_eq!(
            rules.len(),
            2,
            "the rule of a mod's own test is left out: {rules:?}"
        );
        assert_eq!(
            rules[0]["location_predicate"]["predicate_type"],
            "horizon:matter_phase"
        );
        assert_eq!(
            rules[0]["location_predicate"]["phase_to_test_for"],
            "AIR_RAIL_OR_CHAIN"
        );
        assert_eq!(
            rules[1]["position_predicate"]["predicate_type"],
            "horizon:y_value"
        );
        assert_eq!(p[1]["processor_type"], "horizon:mineshaft_sky_view");
        assert_eq!(
            p[2],
            json!({"processor_type": "minecraft:block_ignore", "blocks": ["minecraft:structure_void"]})
        );
        assert_eq!(
            p[3]["delegate"]["processor_type"],
            "horizon:waterlog_in_world_water"
        );
        // The pillar's list, which names the list it is in, is written in once; the pillar inside has none.
        assert_eq!(p[4]["processor_type"], "horizon:pillar");
        assert_eq!(p[4]["direction"], "down");
        let inner = &p[4]["pillar_processor_list"]["processors"];
        assert_eq!(inner[1]["processor_type"], "horizon:mineshaft_sky_view");
        assert_eq!(inner[4]["processor_type"], "horizon:pillar");
        assert!(inner[4].get("pillar_processor_list").is_none());
        assert!(counts().contains_key("rule test repurposed_structures:matter_phase_rule_test"));
        // A game's list named by a pillar stays a name; nothing else of a list of the game's types changes.
        let mut game = json!([{"processor_type": "repurposed_structures:bottom_pillar_processor",
            "pillar_processor_list": "minecraft:mossify_10_percent"}]);
        assert!(processors(&mut game));
        assert_eq!(
            game[0]["pillar_processor_list"],
            "minecraft:mossify_10_percent"
        );
        assert!(!processors(
            &mut json!([{"processor_type": "minecraft:rule", "rules": [
            {"input_predicate": {"predicate_type": "minecraft:block_match", "block": "minecraft:stone"},
             "location_predicate": {"predicate_type": "minecraft:always_true"},
             "output_state": {"Name": "minecraft:air"}}]}])
        ));
    }

    #[test]
    fn processors_of_a_mods_code_are_told_apart() {
        assert!(unread_processor(
            &json!({"processor_type": "villagesandpillages:pillar_processor"})
        ));
        assert!(!unread_processor(&json!({"processor_type": "rule"})));
        assert!(!unread_processor(
            &json!({"processor_type": "lithostitched:condition"})
        ));
        assert!(counts().contains_key("processor villagesandpillages:pillar_processor"));
    }

    #[test]
    fn lithostitcheds_nested_processors_and_providers_are_carried() {
        let mut list = json!({"processors": [
            {"processor_type": "ctov:modular_compat", "modid": "natures_spirit", "reference": "ctov:a"},
            {"processor_type": "lithostitched:condition", "random_mode": "per_block",
                "if_true": {"type": "lithostitched:matching_blocks", "blocks": "minecraft:cobblestone"},
                "then": {"processor_type": "lithostitched:condition",
                    "if_true": {"type": "lithostitched:true"},
                    "then": {"processor_type": "lithostitched:set_block",
                        "state_provider": {"type": "minecraft:simple", "state": {"id": "minecraft:jungle_planks"}}},
                    "else": [{"processor_type": "ctov:modular_compat", "modid": "x", "reference": "ctov:b"},
                        {"processor_type": "lithostitched:set_block", "state_provider": {"type": "minecraft:weighted",
                            "entries": [{"data": {"id": "minecraft:stone"}, "weight": 1}]}}]}},
            {"processor_type": "lithostitched:apply_random", "mode": "per_piece", "processor_lists": [
                {"weight": 1, "data": "ctov:red"},
                {"weight": 1, "data": [{"processor_type": "ctov:modular_compat"}]},
                [{"processor_type": "m:code"}]]},
        ]});
        assert!(processors(&mut list));
        let p = &list["processors"];
        assert_eq!(p[0]["processor_type"], "minecraft:nop");
        let inner = &p[1]["then"];
        assert_eq!(
            inner["then"]["state_provider"]["type"],
            "minecraft:simple_state_provider"
        );
        assert_eq!(inner["else"][0]["processor_type"], "minecraft:nop");
        assert_eq!(
            inner["else"][1]["state_provider"]["type"],
            "minecraft:weighted_state_provider"
        );
        let lists = &p[2]["processor_lists"];
        assert_eq!(lists[0]["data"], "ctov:red");
        assert_eq!(lists[1]["data"][0]["processor_type"], "minecraft:nop");
        assert_eq!(lists[2][0]["processor_type"], "minecraft:nop");
        // Carried once, nothing is left to change.
        assert!(!processors(&mut list));
    }

    #[test]
    fn a_delegating_element_with_a_forced_count_is_guaranteed() {
        let delegate = json!({"element_type": "minecraft:single_pool_element", "location": "maevius:stash_snowy",
            "processors": "minecraft:empty", "projection": "rigid"});
        let mut pool = json!({"elements": [
            {"weight": 5, "element": {"element_type": "lithostitched:delegating", "delegate": delegate,
                "forced_count": 1}},
            {"weight": 1, "element": {"element_type": "lithostitched:delegating", "delegate": delegate}}]});
        assert!(super::pool(&mut pool));
        let e = &pool["elements"][0]["element"];
        assert_eq!(
            (e["element_type"].as_str(), e["count"].as_i64(), e.get("forced_count")),
            (Some("lithostitched:guaranteed"), Some(1), None)
        );
        assert_eq!(e["delegate"], delegate);
        assert_eq!(
            pool["elements"][1]["element"]["element_type"],
            "lithostitched:delegating"
        );
    }

    #[test]
    fn modifier_files_are_told_by_their_folder() {
        assert_eq!(
            modifier_id("data/er/lithostitched/worldgen_modifier/plains_village_house.json").as_deref(),
            Some("er:plains_village_house")
        );
        assert_eq!(
            modifier_id("data/ctov/lithostitched/worldgen_modifier/byg/beach.json").as_deref(),
            Some("ctov:byg/beach")
        );
        assert_eq!(modifier_id("data/er/worldgen/template_pool/a.json"), None);
        assert_eq!(modifier_id("data/er/lithostitched/worldgen_modifier/a.txt"), None);
    }

    #[test]
    fn pool_list_and_set_additions_go_on_the_packs_or_the_games_file() {
        let house = |n: &str| json!({"weight": 5, "element": {"element_type": "minecraft:legacy_single_pool_element",
            "location": n, "processors": "minecraft:empty", "projection": "rigid"}});
        let k = |b: &str, i: &str| (b.to_owned(), i.to_owned());
        let game = BTreeMap::from([
            (k("template_pools", "minecraft:village/plains/houses"),
                json!({"fallback": "minecraft:village/plains/terminators", "elements": [house("minecraft:h1")]})),
            (k("processor_lists", "minecraft:mossify_10_percent"), json!({"processors": []})),
            (k("structure_sets", "minecraft:end_cities"),
                json!({"structures": [{"structure": "minecraft:end_city", "weight": 1}],
                    "placement": {"type": "minecraft:random_spread", "spacing": 20, "separation": 11, "salt": 1}})),
        ]);
        let packs = BTreeMap::from([(k("template_pools", "m:pool"), json!({"elements": []}))]);
        let file = |bundle: &str, id: &str| {
            let key = k(bundle, id);
            packs.get(&key).or_else(|| game.get(&key)).map(Value::to_string)
        };
        let modifiers = [
            ("er:late".to_owned(), json!({"type": "lithostitched:add_template_pool_elements", "priority": 2000,
                "template_pools": "minecraft:village/plains/houses", "elements": [house("er:late")]})),
            ("er:house".to_owned(), json!({"type": "lithostitched:add_template_pool_elements",
                "template_pools": ["minecraft:village/plains/houses", "m:pool", "m:nowhere", "#m:tag"],
                "elements": [house("er:house")]})),
            ("er:early".to_owned(), json!({"type": "lithostitched:add_template_pool_elements", "priority": 10,
                "template_pools": "village/plains/houses", "elements": [house("er:early")]})),
            ("er:moss".to_owned(), json!({"type": "lithostitched:add_processor_list_processors",
                "processor_lists": "minecraft:mossify_10_percent",
                "processors": [{"processor_type": "minecraft:block_rot", "integrity": 0.5}]})),
            ("ec:city".to_owned(), json!({"type": "lithostitched:add_structure_set_entries",
                "fabric:load_conditions": {"condition": "fabric:any_mods_loaded", "values": ["enderscape"]},
                "structure_sets": "minecraft:end_cities",
                "entries": [{"structure": "enderscape:end_city", "weight": 1}]})),
            ("ec:absent".to_owned(), json!({"type": "lithostitched:add_template_pool_elements",
                "neoforge:conditions": [{"type": "neoforge:mod_loaded", "modid": "byg"}],
                "template_pools": "m:pool", "elements": [house("byg:house")]})),
            ("w:config".to_owned(), json!({"type": "lithostitched:add_template_pool_elements",
                "fabric:load_conditions": [{"condition": "waystones:force_spawn_in_villages"}],
                "template_pools": "m:pool", "elements": [house("w:stone")]})),
            ("t:biomes".to_owned(), json!({"type": "lithostitched:add_features", "biomes": "#minecraft:is_overworld"})),
        ]
        .map(|(name, v)| (name, v.to_string()));
        let loaded = |m: &str| ["er", "ec", "enderscape", "w"].contains(&m);
        let out = apply_modifiers(&modifiers, &loaded, &file);
        let got: BTreeMap<(&str, String), Value> = out
            .into_iter()
            .map(|(b, id, json)| ((b, id), serde_json::from_str(&json).unwrap()))
            .collect();
        assert_eq!(got.len(), 4);
        let plains = &got[&("template_pools", "minecraft:village/plains/houses".to_owned())];
        let locations: Vec<&str> = plains["elements"]
            .as_array()
            .unwrap()
            .iter()
            .map(|e| e["element"]["location"].as_str().unwrap())
            .collect();
        // The game's own first, then by priority (10, 1000, 2000); its other fields kept.
        assert_eq!(locations, ["minecraft:h1", "er:early", "er:house", "er:late"]);
        assert_eq!(plains["fallback"], "minecraft:village/plains/terminators");
        // A pack's pool takes the addition; a byg one and a config condition's don't pass.
        assert_eq!(
            got[&("template_pools", "m:pool".to_owned())]["elements"]
                .as_array()
                .unwrap()
                .len(),
            1
        );
        assert_eq!(
            got[&("processor_lists", "minecraft:mossify_10_percent".to_owned())]["processors"][0]["processor_type"],
            "minecraft:block_rot"
        );
        assert_eq!(
            got[&("structure_sets", "minecraft:end_cities".to_owned())]["structures"][1]["structure"],
            "enderscape:end_city"
        );
        assert!(counts().contains_key("modifier lithostitched:add_features"));
        assert!(counts().contains_key("modifier lithostitched:add_template_pool_elements to minecraft:village/plains/houses"));
        // Nothing to apply: nothing changes.
        assert!(apply_modifiers(&[], &loaded, &file).is_empty());
    }
}
