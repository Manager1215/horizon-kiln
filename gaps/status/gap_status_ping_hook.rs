// SPDX-License-Identifier: MIT
// Cancellable HEAD of `net::ping` (horizon-gaps, `status`; a mod's mixin into `ServerStatusPinger`'s status response):
// the server list keeps what a server's status says about the fields a native mod compares (gap_status.rs). The ping
// itself is the function's own, called again (`gap_status::enter`).
fn gap_status_ping(
    address: &str,
    timeout: std::time::Duration,
) -> std::ops::ControlFlow<Result<(serde_json::Value, u128), String>> {
    use crate::multiplayer::gap_status as s;
    if !s::has_matches() {
        return std::ops::ControlFlow::Continue(());
    }
    let Some(_inside) = s::enter("status-ping") else {
        return std::ops::ControlFlow::Continue(());
    };
    let result = crate::net::ping(address, timeout);
    if let Ok((status, _)) = &result {
        s::note(address, status);
    }
    std::ops::ControlFlow::Break(result)
}
