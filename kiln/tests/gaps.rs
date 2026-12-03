// Kiln's bundle carries horizon-gaps' modules as copies (the game's build copies only `kiln/`): each copy must be the
// module's own source in gaps/, byte for byte (D-219, D-233).

use std::path::PathBuf;

fn root() -> PathBuf {
    PathBuf::from(env!("CARGO_MANIFEST_DIR")).join("..")
}

#[test]
fn kilns_copies_of_the_gaps_modules_are_the_modules_own() {
    let files = [
        ("enchantments", "gap_enchantments.rs"),
        ("enchantments", "gap_enchantment_files.rs"),
        ("enchantments", "gap_enchantments_hook.rs"),
        ("enchantments", "gap_enchantment_files_hook.rs"),
        ("stations", "gap_stations.rs"),
        ("stations", "gap_smithing_hook.rs"),
        ("stations", "gap_stations_hook.rs"),
        ("worldgen", "gap_worldgen.rs"),
        ("worldgen", "gap_worldgen_hook.rs"),
        ("worldgen", "gap_worldgen_creation_hook.rs"),
        ("chat", "gap_chat.rs"),
        ("chat", "gap_chat_push_hook.rs"),
        ("chat", "gap_chat_lines_hook.rs"),
        ("chat", "gap_chat_recent_hook.rs"),
        ("chat", "gap_chat_frame_hook.rs"),
        ("chat", "gap_chat_layout_hook.rs"),
        ("chat", "gap_chat_alpha_hook.rs"),
        ("chat", "gap_chat_indicator_hook.rs"),
        ("questions", "gap_questions.rs"),
        ("questions", "gap_unstable_world_hook.rs"),
        ("questions", "gap_experimental_packs_hook.rs"),
        ("questions", "gap_incompatible_pack_hook.rs"),
        ("packs", "gap_packs.rs"),
        ("packs", "gap_global_packs_hook.rs"),
        ("packs", "gap_required_packs_hook.rs"),
        ("status", "gap_status.rs"),
        ("status", "gap_status_extra_hook.rs"),
        ("status", "gap_status_ping_hook.rs"),
        ("status", "gap_status_tooltip_hook.rs"),
        ("mob-persistence", "gap_mob_persistence.rs"),
        ("mob-persistence", "gap_mob_looting_head.rs"),
        ("mob-persistence", "gap_mob_looting_return.rs"),
        ("mods-list", "gap_mods_list.rs"),
        ("mods-list", "gap_mods_list_return.rs"),
        ("portal-exit", "gap_portal_exit.rs"),
        ("portal-exit", "gap_portal_plan_return.rs"),
        ("portal-exit", "gap_player_portal_head.rs"),
        ("portal-exit", "gap_nether_exit_head.rs"),
        ("screens", "gap_screens.rs"),
        ("screens", "gap_word_hook.rs"),
        ("screens", "gap_text_seen_hook.rs"),
        ("screens", "gap_recipe_book_hook.rs"),
        ("tooltips", "gap_tooltips.rs"),
        ("tooltips", "gap_tooltip_box_hook.rs"),
        ("tints", "gap_tints.rs"),
        ("tints", "gap_tints_hook.rs"),
        ("drips", "gap_drips.rs"),
        ("drips", "gap_drips_tick_hook.rs"),
        ("drips", "gap_drips_add_hook.rs"),
        ("pickups", "gap_pickups.rs"),
        ("pickups", "gap_pickups_hook.rs"),
        ("rain-sounds", "gap_rain_sounds.rs"),
        ("rain-sounds", "gap_rain_sounds_hook.rs"),
        ("takeover", "gap_takeover.rs"),
        ("takeover", "gap_takeover_page_hook.rs"),
        ("takeover", "gap_takeover_advancements_hook.rs"),
        ("particles", "gap_particles.rs"),
    ];
    for (module, file) in files {
        let source = std::fs::read(root().join("gaps").join(module).join(file)).unwrap();
        let copy = std::fs::read(root().join("kiln/mixins/kiln").join(file)).unwrap();
        assert!(
            source == copy,
            "kiln/mixins/kiln/{file} differs from gaps/{module}/{file}: copy it again"
        );
    }
}

/// Each `key = "value"` line of a horizon-mixin.toml for `key`, in order.
fn values(toml: &str, key: &str) -> Vec<String> {
    let prefix = format!("{key} = \"");
    toml.lines()
        .filter_map(|l| l.trim().strip_prefix(&prefix))
        .map(|rest| rest.trim_end_matches('"').to_owned())
        .collect()
}

#[test]
fn kilns_bundle_carries_each_gap_modules_injections() {
    // The modules Kiln's bundle carries whole (D-296): each injection of the module's own toml is in Kiln's, at the
    // same target with the same helper, and the module's support module too.
    let kiln = std::fs::read_to_string(root().join("kiln/mixins/kiln/horizon-mixin.toml")).unwrap();
    for module in ["mob-persistence", "mods-list", "portal-exit", "tooltips", "drips", "pickups", "rain-sounds", "takeover"] {
        let own =
            std::fs::read_to_string(root().join("gaps").join(module).join("horizon-mixin.toml"))
                .unwrap();
        assert!(
            kiln.contains(&format!("id = \"gap-{module}\"")),
            "Kiln's bundle has no module gap-{module}"
        );
        for source in values(&own, "source") {
            assert!(
                kiln.contains(&format!("source = \"{source}\"")),
                "{module}: Kiln's bundle lacks {source}"
            );
        }
        let targets = values(&own, "target");
        let helpers = values(&own, "helper");
        assert_eq!(
            targets.len(),
            helpers.len(),
            "{module}: a helper for each injection"
        );
        assert!(!targets.is_empty(), "{module}: no injection");
        for (target, helper) in targets.iter().zip(&helpers) {
            let at = kiln
                .find(&format!("helper = \"{helper}\""))
                .unwrap_or_else(|| panic!("{module}: Kiln's bundle lacks {helper}"));
            let before = &kiln[..at];
            let block = &before[before.rfind("[[injection]]").unwrap()..];
            assert!(
                block.contains(&format!("target = \"{target}\"")),
                "{module}: {helper} isn't at {target} in Kiln's"
            );
        }
    }
}
