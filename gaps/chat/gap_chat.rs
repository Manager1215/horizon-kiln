// SPDX-License-Identifier: MIT
// horizon-gaps `chat`: how much the chat keeps, whether its lines show their indicator bar, how a new line comes in,
// and a message's content changed after it arrived. A public child module of `horizon_client_render::chat` (which
// `horizon_client::chat` re-exports); README.md says what Horizon lacks. Its state is set by whoever fills the gap
// (a native mod, or Kiln from the Java mods' code) and read by the hooks below, which keep Horizon's own behaviour
// while it is the game's.
use super::{COMMAND_HISTORY_FILE, Chat, Line, MAX_PERSISTED_COMMAND_HISTORY, Message};
use crate::hud_layout::{GuiDraw, PoseOp};
use crate::text::Text;
use std::sync::Mutex;
use std::sync::atomic::{AtomicU32, Ordering};

/// `ChatComponent`'s own caps (its literal 100s): the messages it keeps, their wrapped lines, the sent messages.
pub const VANILLA_LIMIT: usize = 100;

/// A tick's length: a line's age is counted in the chat's ticks (`Line::added`), an intro in milliseconds.
const TICK_MS: f32 = 50.0;

/// One point of a new line's intro: `age_ms` after it was added, the chat is drawn moved by (`dx`, `dy`) GUI pixels
/// (outside the chat's scale) and the line at `opacity` times its fade. Between two points both go linearly; before
/// the first and past the last, they hold.
#[derive(Clone, Copy, Debug, PartialEq)]
pub struct IntroPoint {
    pub age_ms: f32,
    pub dx: f32,
    pub dy: f32,
    pub opacity: f32,
}

impl IntroPoint {
    /// Points written `age:dx:dy:opacity`, comma-separated, as a text channel carries them; a malformed point is left
    /// out, and the rest are sorted by age.
    pub fn parse_list(text: &str) -> Vec<IntroPoint> {
        let mut points: Vec<IntroPoint> = text
            .split(',')
            .filter_map(|point| {
                let mut f = point.trim().split(':').map(str::parse::<f32>);
                let point = IntroPoint {
                    age_ms: f.next()?.ok()?,
                    dx: f.next()?.ok()?,
                    dy: f.next()?.ok()?,
                    opacity: f.next()?.ok()?,
                };
                let finite = [point.age_ms, point.dx, point.dy, point.opacity]
                    .iter()
                    .all(|v| v.is_finite());
                (f.next().is_none() && finite).then_some(point)
            })
            .collect();
        points.sort_by(|a, b| a.age_ms.total_cmp(&b.age_ms));
        points
    }
}

/// What the gap changes of the chat: Horizon's own as long as nothing set it (`Look::default`).
#[derive(Clone, Debug, PartialEq)]
pub struct Look {
    /// The messages kept (`ChatComponent.addMessageToQueue`'s cap).
    pub messages: usize,
    /// The wrapped lines kept (`addMessageToDisplayQueue`'s cap).
    pub lines: usize,
    /// The sent messages and commands the chat screen's arrows go through (`addRecentChat`'s cap).
    pub recent: usize,
    /// Whether a line's indicator bar is hidden (a mod's `GuiMessage.Line.tag` answering none), over the game's
    /// setting; None leaves the setting's.
    pub indicator_hidden: Option<bool>,
    /// A new line's intro; empty for none (Horizon's own, its smooth chat extra included).
    pub intro: Vec<IntroPoint>,
}

impl Look {
    const fn vanilla() -> Self {
        Look {
            messages: VANILLA_LIMIT,
            lines: VANILLA_LIMIT,
            recent: VANILLA_LIMIT,
            indicator_hidden: None,
            intro: Vec::new(),
        }
    }
}

impl Default for Look {
    fn default() -> Self {
        Self::vanilla()
    }
}

static LOOK: Mutex<Look> = Mutex::new(Look::vanilla());

/// The frame's ticks with their fraction, as `Chat::layout` got them (`frame`): its fade gets whole ticks unless
/// Horizon's smooth chat extra is on, which an intro of a few milliseconds can't do with.
static FRAME_TICKS: AtomicU32 = AtomicU32::new(0);

/// The chat's look as now set.
pub fn current() -> Look {
    LOOK.lock().map(|look| look.clone()).unwrap_or_default()
}

/// Back to Horizon's own (the game's caps, its setting's indicator, no intro).
pub fn reset() {
    if let Ok(mut look) = LOOK.lock() {
        *look = Look::vanilla();
    }
}

/// How many messages and wrapped lines the chat keeps (at least one each). Lowering them trims the chat at its next
/// message.
pub fn set_history(messages: usize, lines: usize) {
    if let Ok(mut look) = LOOK.lock() {
        look.messages = messages.max(1);
        look.lines = lines.max(1);
    }
}

/// How many sent messages and commands the chat screen's history keeps (at least one). The commands saved to
/// `command_history.txt` keep the game's 50.
pub fn set_recent_history(recent: usize) {
    if let Ok(mut look) = LOOK.lock() {
        look.recent = recent.max(1);
    }
}

/// Whether the lines' indicator bar is hidden whatever the setting says; None gives the setting back.
pub fn set_indicator_hidden(hidden: Option<bool>) {
    if let Ok(mut look) = LOOK.lock() {
        look.indicator_hidden = hidden;
    }
}

/// A new line's intro (`IntroPoint`); empty for none.
pub fn set_intro(mut points: Vec<IntroPoint>) {
    points.retain(|p| [p.age_ms, p.dx, p.dy, p.opacity].iter().all(|v| v.is_finite()));
    points.sort_by(|a, b| a.age_ms.total_cmp(&b.age_ms));
    if let Ok(mut look) = LOOK.lock() {
        look.intro = points;
    }
}

/// A message's content changed after it arrived (`ChatComponent.addMessage`'s `GuiMessage` as a mod's mixin made
/// it, a head before the sender's name): the `arrival`-th message the chat took (`Chat::received` counts them from
/// 0) gets `content`, and the chat's lines are wrapped again. False when the chat no longer has it.
pub fn replace(chat: &mut Chat, atlas: &crate::hud::HudAtlas, arrival: u64, content: Text) -> bool {
    replace_with(chat, &atlas.font, arrival, content)
}

fn replace_with(chat: &mut Chat, font: &crate::font::Font, arrival: u64, content: Text) -> bool {
    let Some(back) = chat.received.checked_sub(arrival.saturating_add(1)) else {
        return false;
    };
    let Ok(index) = usize::try_from(back) else {
        return false;
    };
    let Some(message) = chat.messages.get_mut(index) else {
        return false;
    };
    message.content = content;
    chat.rewrap(font);
    true
}

/// The lines' indicator bar as set over the game's setting: right before the chat draws (`Game::draw_chat` sets
/// `hide_indicator` from the setting each frame).
pub fn indicator(chat: &mut Chat) {
    if let Some(hidden) = LOOK.lock().ok().and_then(|look| look.indicator_hidden) {
        chat.hide_indicator = hidden;
    }
}

/// Head of `Chat::push_message` with another cap than the game's: the message is added as Horizon adds it, the
/// messages trimmed to the cap. False leaves it to Horizon's.
pub(super) fn push(chat: &mut Chat, font: &crate::font::Font, message: &Message, focused: bool) -> bool {
    let limit = LOOK.lock().map_or(VANILLA_LIMIT, |look| look.messages);
    if limit == VANILLA_LIMIT {
        return false;
    }
    if !chat.abilities.shows(message.source) {
        return true;
    }
    let plain = message.content.plain();
    crate::logging::write_only(log::Level::Info, &format!("[CHAT] {plain}"));
    if chat.log {
        println!("[CHAT] {plain}");
    }
    chat.add_lines(font, message, focused);
    chat.messages.insert(0, message.clone());
    chat.messages.truncate(limit);
    chat.received += 1;
    true
}

/// Head of `Chat::add_lines` with another cap than the game's: the message's lines as Horizon wraps them, the lines
/// trimmed to the cap. False leaves it to Horizon's.
pub(super) fn add_lines(chat: &mut Chat, font: &crate::font::Font, message: &Message, focused: bool) -> bool {
    let limit = LOOK.lock().map_or(VANILLA_LIMIT, |look| look.lines);
    if limit == VANILLA_LIMIT {
        return false;
    }
    // GuiMessage.splitLines: room for the tag's icon (its width, 4 before and 2 after).
    let icon = if message.tag.as_ref().is_some_and(|tag| tag.icon) {
        9 + 4 + 2
    } else {
        0
    };
    let width = chat.max_width() - icon;
    let content = chat.displayed(&message.content);
    for line in font.wrap_components(&content, width) {
        if focused && chat.scroll > 0 {
            chat.new_since_scroll = true;
            chat.scroll_by(1, focused);
        }
        chat.lines.insert(
            0,
            Line {
                added: message.added,
                content: line,
                tag: message.tag.clone(),
            },
        );
    }
    chat.lines.truncate(limit);
    true
}

/// Head of `Chat::add_recent` with another cap than the game's: the sent message joins the history as Horizon adds
/// it (a command also to the saved command history, which keeps the game's 50). False leaves it to Horizon's.
pub(super) fn add_recent(chat: &mut Chat, message: &str) -> bool {
    let limit = LOOK.lock().map_or(VANILLA_LIMIT, |look| look.recent);
    if limit == VANILLA_LIMIT {
        return false;
    }
    if chat.recent.last().map(String::as_str) != Some(message) {
        if chat.recent.len() >= limit {
            let over = chat.recent.len() + 1 - limit;
            chat.recent.drain(..over);
        }
        chat.recent.push(message.to_owned());
    }
    if message.starts_with('/') && chat.commands.last().map(String::as_str) != Some(message) {
        if chat.commands.len() >= MAX_PERSISTED_COMMAND_HISTORY {
            chat.commands.remove(0);
        }
        chat.commands.push(message.to_owned());
        if let Some(file) = &chat.history_file {
            let mut text = chat.commands.join("\n");
            text.push('\n');
            if let Err(e) = std::fs::write(file, text) {
                log::error!("Failed to write {COMMAND_HISTORY_FILE}, command history will be missing: {e}");
            }
        }
    }
    true
}

/// Head of `Chat::layout`: the frame's ticks, for the intro's opacity (`alpha`).
pub(super) fn frame(ticks: f32) {
    FRAME_TICKS.store(ticks.to_bits(), Ordering::Relaxed);
}

/// A line's age in milliseconds at `ticks`.
fn age_ms(ticks: f32, added: u64) -> f32 {
    ((ticks - added as f32) * TICK_MS).max(0.0)
}

/// The intro's (dx, dy, opacity) at `age_ms`; None without an intro.
fn intro_at(points: &[IntroPoint], age_ms: f32) -> Option<(f32, f32, f32)> {
    let first = points.first()?;
    let last = points.last()?;
    let value = |p: &IntroPoint| (p.dx, p.dy, p.opacity);
    if age_ms <= first.age_ms {
        return Some(value(first));
    }
    if age_ms >= last.age_ms {
        return Some(value(last));
    }
    let i = points.iter().position(|p| p.age_ms > age_ms)?;
    let (a, b) = (&points[i - 1], &points[i]);
    let span = b.age_ms - a.age_ms;
    let t = if span > 0.0 { (age_ms - a.age_ms) / span } else { 1.0 };
    let mix = |x: f32, y: f32| x + (y - x) * t;
    Some((mix(a.dx, b.dx), mix(a.dy, b.dy), mix(a.opacity, b.opacity)))
}

/// Return of `Chat::layout`: with an intro, the chat's draws moved by its offset at the newest line's age, as a mod
/// moves the whole chat while a new message comes in. Not while the chat is scrolled up.
pub(super) fn layout(chat: &Chat, ticks: f32, draws: Vec<GuiDraw>) -> Vec<GuiDraw> {
    if draws.is_empty() || chat.scroll != 0 {
        return draws;
    }
    let Some(newest) = chat.lines.first() else {
        return draws;
    };
    let offset = LOOK
        .lock()
        .ok()
        .and_then(|look| intro_at(&look.intro, age_ms(ticks, newest.added)));
    let Some((dx, dy, _)) = offset else {
        return draws;
    };
    if dx == 0.0 && dy == 0.0 {
        return draws;
    }
    let mut moved = Vec::with_capacity(draws.len() + 2);
    moved.push(GuiDraw::Push(vec![PoseOp::Translate(dx, dy)]));
    moved.extend(draws);
    moved.push(GuiDraw::Pop);
    moved
}

/// Return of the chat's fade (`time_alpha`, the unfocused chat's): times the intro's opacity at the line's age, by
/// the frame's ticks (`frame`).
pub(super) fn alpha(value: f32, added: u64) -> f32 {
    let ticks = f32::from_bits(FRAME_TICKS.load(Ordering::Relaxed));
    let opacity = LOOK
        .lock()
        .ok()
        .and_then(|look| intro_at(&look.intro, age_ms(ticks, added)));
    match opacity {
        Some((_, _, opacity)) => value * opacity.clamp(0.0, 1.0),
        None => value,
    }
}

#[cfg(test)]
mod tests {
    use super::*;
    use crate::{font::Font, hud::Rect};
    use std::{collections::HashMap, path::Path};

    /// The module's state is one for the process: its tests take turns.
    static TURN: Mutex<()> = Mutex::new(());

    fn font() -> Font {
        // The missing-glyph metrics, as Horizon's own chat tests: no game assets.
        Font::load(
            Path::new("/nonexistent-horizon-gaps-chat-test-resources"),
            &HashMap::new(),
            &[],
            (1, 1),
            (0, 0),
            Rect {
                u0: 0.0,
                v0: 0.0,
                u1: 1.0,
                v1: 1.0,
                w: 1,
                h: 1,
            },
        )
    }

    fn say(chat: &mut Chat, font: &Font, text: &str, ticks: u64) {
        chat.add_message(font, Text::literal(text), None, super::super::ChatSource::Server, ticks, false);
    }

    #[test]
    fn the_caps_are_the_games_until_set_then_the_chat_keeps_more() {
        let _turn = TURN.lock().unwrap_or_else(|e| e.into_inner());
        reset();
        let font = font();
        let mut chat = Chat::default();
        for i in 0..150 {
            say(&mut chat, &font, &format!("m{i}"), i);
        }
        assert_eq!((chat.messages.len(), chat.lines.len()), (100, 100), "the game's own cap");
        set_history(16384, 16384);
        set_recent_history(16384);
        for i in 150..400 {
            say(&mut chat, &font, &format!("m{i}"), i);
        }
        assert_eq!(chat.messages.len(), 350, "the 100 kept, then all 250 new ones");
        assert_eq!(chat.lines.len(), 350);
        assert_eq!(chat.received, 400);
        assert_eq!(chat.recent_lines(1), vec!["m399".to_owned()]);
        for i in 0..150 {
            chat.add_recent(&format!("sent {i}"));
        }
        chat.add_recent("sent 149");
        assert_eq!(chat.recent.len(), 150, "past the game's 100, the same one twice once");
        set_history(10, 12);
        say(&mut chat, &font, "last", 400);
        assert_eq!((chat.messages.len(), chat.lines.len()), (10, 12), "a lower cap trims at the next");
        reset();
    }

    #[test]
    fn a_message_is_replaced_by_its_arrival_number() {
        let _turn = TURN.lock().unwrap_or_else(|e| e.into_inner());
        reset();
        let font = font();
        let mut chat = Chat::default();
        for (i, text) in ["first", "second", "third"].iter().enumerate() {
            say(&mut chat, &font, text, i as u64);
        }
        assert!(replace_with(&mut chat, &font, 1, Text::literal("[head] second")));
        assert_eq!(
            chat.recent_lines(3),
            vec!["third".to_owned(), "[head] second".to_owned(), "first".to_owned()]
        );
        assert!(chat.lines.iter().any(|l| l.content.plain() == "[head] second"), "wrapped again");
        assert!(!replace_with(&mut chat, &font, 3, Text::literal("not yet")));
        chat.clear();
        assert!(!replace_with(&mut chat, &font, 2, Text::literal("gone")));
    }

    #[test]
    fn an_intro_moves_the_chat_and_fades_the_new_line_in() {
        let _turn = TURN.lock().unwrap_or_else(|e| e.into_inner());
        reset();
        let font = font();
        let mut chat = Chat::default();
        say(&mut chat, &font, "hi", 100);
        // The intro's push is the first draw, a lone translation; the chat's own starts with its scale.
        let moved = |draws: &[GuiDraw]| match draws.first() {
            Some(GuiDraw::Push(ops)) => match ops.as_slice() {
                [PoseOp::Translate(dx, dy)] => Some((*dx, *dy)),
                _ => None,
            },
            _ => None,
        };
        let text_alpha = |draws: &[GuiDraw]| {
            draws.iter().find_map(|d| match d {
                GuiDraw::Text { color, .. } => Some(color >> 24),
                _ => None,
            })
        };
        let settled = chat.layout(361, 110.0, false);
        assert_eq!(moved(&settled), None, "no intro: Horizon's own");
        assert_eq!(
            IntroPoint::parse_list("150:0:0:1, 0:0:7.2:0,bad,75:0:3.6:0.5"),
            vec![
                IntroPoint { age_ms: 0.0, dx: 0.0, dy: 7.2, opacity: 0.0 },
                IntroPoint { age_ms: 75.0, dx: 0.0, dy: 3.6, opacity: 0.5 },
                IntroPoint { age_ms: 150.0, dx: 0.0, dy: 0.0, opacity: 1.0 },
            ]
        );
        set_intro(IntroPoint::parse_list("0:0:7.2:0,75:0:3.6:0.5,150:0:0:1"));
        // 1.5 ticks after it came: 75 ms, halfway.
        let halfway = chat.layout(361, 101.5, false);
        let (dx, dy) = moved(&halfway).expect("the chat moved down");
        assert!(dx == 0.0 && (dy - 3.6).abs() < 1.0e-4, "{dy}");
        assert!(matches!(halfway.last(), Some(GuiDraw::Pop)));
        let faint = text_alpha(&halfway).expect("half opaque shows");
        let whole = text_alpha(&chat.layout(361, 110.0, false)).expect("settled");
        assert!(faint < whole, "{faint} < {whole}");
        assert_eq!(moved(&chat.layout(361, 110.0, false)), None, "settled: in place");
        // Scrolled up, the chat stays where it is.
        chat.scroll = 1;
        assert_eq!(moved(&chat.layout(361, 101.5, true)), None);
        reset();
    }

    #[test]
    fn the_indicator_follows_what_was_set_over_the_setting() {
        let _turn = TURN.lock().unwrap_or_else(|e| e.into_inner());
        reset();
        let mut chat = Chat::default();
        indicator(&mut chat);
        assert!(!chat.hide_indicator, "unset: the setting's");
        set_indicator_hidden(Some(true));
        indicator(&mut chat);
        assert!(chat.hide_indicator);
        set_indicator_hidden(Some(false));
        indicator(&mut chat);
        assert!(!chat.hide_indicator);
        reset();
    }
}
