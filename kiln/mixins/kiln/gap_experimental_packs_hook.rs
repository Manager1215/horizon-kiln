// SPDX-License-Identifier: MIT
// Cancellable HEAD of `Title::offer_data_packs` (horizon-gaps, `questions`; `CreateWorldScreen.tryApplyNewDataPacks`):
// when a native mod answered that its code doesn't confirm experimental features, the picked data packs apply at once,
// as Horizon applies a selection without feature packs; otherwise Horizon's own runs (it asks when they need them).
fn gap_experimental_packs(title: &mut Title, ids: &[String]) -> std::ops::ControlFlow<()> {
    let answer = horizon_client_render::pack_screen::gap_questions::answers().experimental_packs;
    if answer == Some(false) {
        title.set_data_packs(ids.to_vec());
        title.preparing = true;
        return std::ops::ControlFlow::Break(());
    }
    std::ops::ControlFlow::Continue(())
}
