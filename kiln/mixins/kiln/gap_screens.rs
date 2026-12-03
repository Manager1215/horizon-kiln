// SPDX-License-Identifier: MIT
// horizon-gaps `screens`: what a native mod changes on the game's own screens, which Horizon draws and runs in Rust
// with no hook for it: a widget of the game's taken away (the recipe book and its button), and the word rule of the
// game's text fields (`EditBox.getWordPosition`). A public child module of `horizon_client_render::ui`; std only, so a
// mod's own tests can include it. README.md says what Horizon lacks.
use std::collections::{BTreeSet, VecDeque};
use std::sync::Mutex;

/// The widgets of the game's screens a mod took away, by vanilla's name of the widget: `recipe_book` (the recipe
/// book's button and its panel, `AbstractRecipeBookScreen.initButton` and `RecipeBookComponent`).
static HIDDEN: Mutex<BTreeSet<String>> = Mutex::new(BTreeSet::new());

/// The widget names this module knows; another name is kept and answered but no hook of the game asks for it.
pub const WIDGETS: [&str; 1] = ["recipe_book"];

/// Take widget `name` away from the game's screens (`hide` true), or give it back.
pub fn hide(name: &str, hide: bool) {
    let mut hidden = HIDDEN.lock().unwrap_or_else(|e| e.into_inner());
    if hide {
        hidden.insert(name.to_owned());
    } else {
        hidden.remove(name);
    }
}

/// Whether a mod took widget `name` away.
pub fn hidden(name: &str) -> bool {
    HIDDEN
        .lock()
        .unwrap_or_else(|e| e.into_inner())
        .contains(name)
}

/// The text fields' word rule as a mod gives it: for a text, each character position's word to the left and to the
/// right (`getWordPosition(-1, i, true)` and `(1, i, true)`), as the mod's code computed them. The game asks
/// synchronously and a mod's code may answer later (another thread, another process), so the rule is a table per text,
/// asked for when the game first sees the text and used once it is there; until then the game's own rule answers.
struct Words {
    /// Whether a mod gives a rule at all (false: the game's own, nothing asked).
    on: bool,
    /// Tables by text, the newest last; a few texts are kept (a field's text before and after a change).
    tables: VecDeque<(String, Vec<usize>, Vec<usize>)>,
    /// Texts the game met with no table yet, for the mod to compute, each once.
    wanted: Vec<String>,
    asked: BTreeSet<String>,
}

static WORDS: Mutex<Words> = Mutex::new(Words {
    on: false,
    tables: VecDeque::new(),
    wanted: Vec::new(),
    asked: BTreeSet::new(),
});

/// How many texts' tables are kept.
const KEPT: usize = 8;
/// The longest text a table is asked for (a chat line is 256; a book page uses its own rule).
const LONGEST: usize = 512;

fn words() -> std::sync::MutexGuard<'static, Words> {
    WORDS.lock().unwrap_or_else(|e| e.into_inner())
}

/// A mod gives the text fields' word rule (`true`), or no longer does (the game's own again; the tables go).
pub fn set_word_rule(on: bool) {
    let mut w = words();
    w.on = on;
    if !on {
        w.tables.clear();
        w.wanted.clear();
        w.asked.clear();
    }
}

/// Whether a mod gives the word rule.
pub fn word_rule() -> bool {
    words().on
}

/// The game met `value` in a text field (it typed, it moved the cursor): its table is asked for now, so a word move
/// that follows finds it.
pub fn seen(value: &str) {
    let mut w = words();
    if !w.on || value.is_empty() || value.chars().count() > LONGEST {
        return;
    }
    if w.tables.iter().any(|(t, _, _)| t == value) || w.asked.contains(value) {
        return;
    }
    w.asked.insert(value.to_owned());
    w.wanted.push(value.to_owned());
}

/// The texts whose tables the mod is to compute, once each.
pub fn take_wanted() -> Vec<String> {
    std::mem::take(&mut words().wanted)
}

/// The mod's table for `text`: `left[i]` and `right[i]` for each character position `i` (0 to the length). A table
/// of another length is refused (false).
pub fn set_words(text: &str, left: Vec<usize>, right: Vec<usize>) -> bool {
    let len = text.chars().count();
    if left.len() != len + 1
        || right.len() != len + 1
        || left.iter().chain(&right).any(|&p| p > len)
    {
        return false;
    }
    let mut w = words();
    w.asked.remove(text);
    w.tables.retain(|(t, _, _)| t != text);
    w.tables.push_back((text.to_owned(), left, right));
    while w.tables.len() > KEPT {
        w.tables.pop_front();
    }
    true
}

/// `getWordPosition(dir, from)` of a game's text field holding `value`, by the mod's rule: `None` when no mod gives
/// one or its table for this text isn't there yet (then it is asked for, and the game's own rule answers this time).
/// `dir` beyond one word steps the table again, as vanilla's loop does.
pub fn word(value: &str, dir: isize, from: usize) -> Option<usize> {
    let mut w = words();
    if !w.on {
        return None;
    }
    let Some(i) = w.tables.iter().rposition(|(t, _, _)| t == value) else {
        drop(w);
        seen(value);
        return None;
    };
    let (_, left, right) = &w.tables[i];
    let table = if dir < 0 { left } else { right };
    let mut at = from.min(table.len() - 1);
    for _ in 0..dir.unsigned_abs() {
        at = table[at];
    }
    // The text used last is the last to go.
    if let Some(entry) = w.tables.remove(i) {
        w.tables.push_back(entry);
    }
    Some(at)
}
