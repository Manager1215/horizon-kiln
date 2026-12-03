// SPDX-License-Identifier: MIT
// RETURN of the mesher's `Tints::get` (horizon-gaps, `tints`; `ClientLevel.calculateBlockTint` behind its cache): the
// blended tint of a block with what a resolver of a mod's answered for its column on it (gap_tints.rs).
fn gap_tints(resolver: Resolver, tints: &Tints<'_>, x: i32, z: i32, value: u32) -> u32 {
    self::gap_tints::apply(resolver as u8, [tints.origin[0], tints.origin[1]], x, z, value)
}
