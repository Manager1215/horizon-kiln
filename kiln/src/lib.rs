// The bundle's modules as one library for `cargo test`, at the paths the game gives them
// (`crate::game::kiln`, `crate::game::kiln_jvm`, `crate::game::kiln_structures`, `crate::game::kiln_loot`,
// `crate::game::kiln_carry`), so they name each other the same way in both.

#[path = "../mixins/kiln"]
pub mod game {
    #[path = "runtime.rs"]
    pub mod kiln;
    #[path = "carry.rs"]
    pub mod kiln_carry;
    #[path = "convention_tags.rs"]
    pub mod kiln_convention_tags;
    #[path = "gaps_run.rs"]
    pub mod kiln_gaps_run;
    #[path = "jvm.rs"]
    pub mod kiln_jvm;
    #[path = "loot.rs"]
    pub mod kiln_loot;
    #[path = "sprites.rs"]
    pub mod kiln_sprites;
    #[path = "structures.rs"]
    pub mod kiln_structures;
    // horizon-gaps `worldgen` (D-299): in the game a child of `horizon_world::worldgen::overrides`; it needs
    // only serde_json and log, so its tests run here too.
    #[path = "gap_worldgen.rs"]
    pub mod gap_worldgen;
}
