// SPDX-License-Identifier: MIT
// RETURN of `datapack::enabled_ids` (horizon-gaps, `packs`; Global Packs' required packs): a required pack a native
// mod adds is on in every world, even one whose saved list turned it off.
fn gap_required_packs(mut enabled: Vec<String>, packs: &[DataPack]) -> Vec<String> {
    let available: Vec<String> = packs.iter().map(|p| p.id.clone()).collect();
    let required = self::gap_packs::required_to_enable(&enabled, &available);
    enabled.extend(required);
    enabled
}
