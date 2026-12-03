// SPDX-License-Identifier: MIT
// RETURN of `save::world_gen_unstable` (horizon-gaps, `questions`; `WorldOpenFlows.openWorldCheckWorldStemCompatibility`'s
// `unstable`): a world whose generation is experimental opens without the backup question when a native mod answered
// that its code doesn't ask it (gap_questions.rs).
fn gap_unstable_world(unstable: bool) -> bool {
    horizon_client_render::pack_screen::gap_questions::asks(
        unstable,
        horizon_client_render::pack_screen::gap_questions::answers().unstable_world,
    )
}
