// SPDX-License-Identifier: MIT
// Cancellable HEAD of `multiplayer::Screen::draw_tooltip` (horizon-gaps, `status`; a mod's mixin into
// `ServerSelectionList.OnlineServerEntry`'s drawing, Better Compatibility Checker's): over a server's status icon, the
// tooltip is the ping's line and then what the server's status said about the fields a native mod compares. Without
// such a field it is Horizon's own.
fn gap_status_tooltip(
    screen: &Screen,
    atlas: &HudAtlas,
    batch: &mut HudBatch,
    cursor: (f32, f32),
) -> std::ops::ControlFlow<()> {
    let Screen::List {
        servers,
        pings,
        lan,
        scroll,
        ..
    } = screen
    else {
        return std::ops::ControlFlow::Continue(());
    };
    let size = (batch.width.ceil(), batch.height.ceil());
    let (top, bottom, _) = list_area(size.0, size.1);
    let mut scroll = *scroll;
    scroll.clamp(top, bottom, content_height(servers.len(), lan.games().len()));
    let Some(Row::Server(i)) = row_at(servers.len(), 0, cursor, size, scroll.amount) else {
        return std::ops::ControlFlow::Continue(());
    };
    let extra = self::gap_status::lines(&servers[i].ip);
    if extra.is_empty() {
        return std::ops::ControlFlow::Continue(());
    }
    let ping = {
        let pings = pings.lock().unwrap();
        ping_tooltip(servers, &pings, size, scroll.amount, cursor)
    };
    let Some(ping) = ping else {
        return std::ops::ControlFlow::Continue(());
    };
    let mut lines = vec![ping];
    lines.extend(extra);
    crate::ui::tooltip(batch, atlas, &lines, cursor);
    std::ops::ControlFlow::Break(())
}
