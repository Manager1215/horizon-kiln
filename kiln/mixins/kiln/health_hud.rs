// The player's rows (armour, hearts, food, air) while riding a living mount, laid out as the mods' mixins in the
// game's Hud make vanilla's choices (D-304): Better Mount HUD keeps the food row (its redirect makes
// getVehicleMaxHearts 0 there) and moves the air row above the mount's hearts. Horizon's own layout, given what Java's
// HUD answered; nothing answered, or the same as Horizon's, leaves Horizon's.
fn kiln_health_hud(
    game: &mut crate::game::Game<'_>,
    inputs: &horizon_client::hud_layout::HealthInputs,
    wi: i32,
    hi: i32,
    draws: &mut Option<Vec<horizon_client::hud_layout::GuiDraw>>,
) {
    use crate::game::kiln as m;
    use horizon_client::hud_layout::{GuiDraw, HealthInputs};
    if draws.is_some() || inputs.vehicle_hearts == 0 || !game.native_on(m::ID) || !game.native_window() {
        return;
    }
    let food = m::hud_number("vehicle_food").unwrap_or(inputs.vehicle_hearts);
    let air = m::hud_number("air_shift").unwrap_or(0);
    if food == inputs.vehicle_hearts && air == 0 {
        return;
    }
    let answered = HealthInputs {
        tick: inputs.tick,
        millis: inputs.millis,
        health: inputs.health,
        max_health: inputs.max_health,
        absorption: inputs.absorption,
        armor: inputs.armor,
        food: inputs.food,
        saturation: inputs.saturation,
        kind: inputs.kind,
        regeneration: inputs.regeneration,
        hunger: inputs.hunger,
        hardcore: inputs.hardcore,
        damage_cooldown: inputs.damage_cooldown,
        air: inputs.air,
        max_air: inputs.max_air,
        under_water: inputs.under_water,
        vehicle_hearts: food,
    };
    let mut out = game.health_hud.layout(&answered, wi, hi);
    for draw in &mut out {
        if let GuiDraw::Sprite { sprite, y, .. } = draw
            && sprite.starts_with("hud/air")
        {
            *y += air;
        }
    }
    // The mount's rows still stand over the right side, as many as Horizon draws.
    if food == 0 {
        game.health_hud.right_height += 10 * ((inputs.vehicle_hearts + 9) / 10);
    }
    *draws = Some(out);
}
