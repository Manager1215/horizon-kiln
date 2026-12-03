// SPDX-License-Identifier: MIT
// HEAD of `add_pickup_toward` (horizon-gaps, `pickups`; `ClientPacketListener.handleTakeItemEntity`, which adds the
// game's `ItemPickupParticle`): what was taken and by whom, for a native mod (gap_pickups.rs).
fn gap_pickups_add(taken: &Taken, collector: Collector) {
    use crate::game::gap_pickups as g;
    if !g::is_on() {
        return;
    }
    let (entity, what) = match taken {
        Taken::Item(i) => (i.id, g::What::Item(i.stack.clone())),
        Taken::Orb(o) => (o.id, g::What::Orb(o.value)),
        Taken::Arrow(a) => (a.id, g::What::Arrow),
        Taken::Trident(t) => (t.id, g::What::Trident(t.stack.clone())),
    };
    let collector = match collector {
        Collector::Player => None,
        Collector::Mob(id) => Some(id),
    };
    g::note(g::Taken { entity, what, collector, at: taken.position() });
}
