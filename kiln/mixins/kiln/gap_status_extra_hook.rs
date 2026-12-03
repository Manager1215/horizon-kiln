// SPDX-License-Identifier: MIT
// Cancellable HEAD of `lan::Shared::status_json` (horizon-gaps, `status`; a mod's mixin at
// `MinecraftServer.buildServerStatus`'s RETURN, Better Compatibility Checker's): this game's LAN world answers a ping
// with the fields a native mod adds. The function's own status is read by calling it again (`gap_status::enter`).
fn gap_status_extra(shared: &Shared) -> std::ops::ControlFlow<String> {
    use crate::multiplayer::gap_status as s;
    if !s::has_extra() {
        return std::ops::ControlFlow::Continue(());
    }
    let Some(_inside) = s::enter("status-extra") else {
        return std::ops::ControlFlow::Continue(());
    };
    std::ops::ControlFlow::Break(s::with_extra(&shared.status_json()))
}
