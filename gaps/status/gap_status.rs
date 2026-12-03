// SPDX-License-Identifier: MIT
// horizon-gaps `status`: fields a native mod adds to the status its LAN world answers a ping with, and a field it
// compares in the servers' status in the server list (a modpack's name and version). A public child module of
// `horizon_client_lib::multiplayer`; README.md says what Horizon lacks.
use serde_json::Value;
use std::collections::HashMap;
use std::sync::Mutex;

/// A status field the server list compares: the server's `key` against this game's `local` value, on the `compare`
/// keys of both objects (all of the value when empty), and the tooltip lines that say so: a language key and the text
/// used without one, `%s` taking the server's value and then this game's (`describe`); `\n` starts a line and `§` codes
/// style it.
#[derive(Clone, Debug, PartialEq)]
pub struct Match {
    pub key: String,
    pub local: Value,
    pub compare: Vec<String>,
    pub same: (String, String),
    pub different: (String, String),
}

/// What a server's status said about one compared field.
#[derive(Clone, Debug, PartialEq)]
pub struct Verdict {
    pub key: String,
    pub same: bool,
    pub server: Value,
}

static EXTRA: Mutex<Vec<(String, Value)>> = Mutex::new(Vec::new());
static MATCHES: Mutex<Vec<Match>> = Mutex::new(Vec::new());
static SEEN: Mutex<Option<HashMap<String, Vec<Verdict>>>> = Mutex::new(None);

/// The fields a native mod adds to this game's own status (its LAN world's); each later call replaces them all.
pub fn set_extra(fields: Vec<(String, Value)>) {
    if let Ok(mut e) = EXTRA.lock() {
        *e = fields;
    }
}

/// The fields the server list compares; each later call replaces them all and forgets what servers said.
pub fn set_matches(matches: Vec<Match>) {
    if let Ok(mut m) = MATCHES.lock() {
        *m = matches;
    }
    if let Ok(mut s) = SEEN.lock() {
        *s = None;
    }
}

/// Whether a native mod set fields for this game's own status.
pub fn has_extra() -> bool {
    EXTRA.lock().is_ok_and(|e| !e.is_empty())
}

/// Whether a native mod set fields the server list compares.
pub fn has_matches() -> bool {
    MATCHES.lock().is_ok_and(|m| !m.is_empty())
}

thread_local! {
    static INSIDE: std::cell::RefCell<Vec<&'static str>> = const { std::cell::RefCell::new(Vec::new()) };
}

/// While it lives, this thread is inside the hook named `hook`.
pub struct Inside(&'static str);

impl Drop for Inside {
    fn drop(&mut self) {
        INSIDE.with(|i| i.borrow_mut().retain(|h| *h != self.0));
    }
}

/// The hooks' guard: a HEAD hook calls the function it hooks once more to read its own result (Horizon's mixin tool
/// takes no RETURN hook on a function with a nested item, such as a `use`), and that call goes straight through.
/// `None` when this thread is already inside `hook`.
pub fn enter(hook: &'static str) -> Option<Inside> {
    INSIDE.with(|i| {
        let mut i = i.borrow_mut();
        if i.contains(&hook) {
            return None;
        }
        i.push(hook);
        Some(Inside(hook))
    })
}

/// A status JSON with the extra fields in it (a field of the same name is replaced); unchanged without any, or when
/// it isn't a JSON object.
pub fn with_extra(json: &str) -> String {
    let extra = EXTRA.lock().map(|e| e.clone()).unwrap_or_default();
    if extra.is_empty() {
        return json.to_owned();
    }
    let Ok(Value::Object(mut status)) = serde_json::from_str::<Value>(json) else {
        return json.to_owned();
    };
    for (key, value) in extra {
        status.insert(key, value);
    }
    serde_json::to_string(&Value::Object(status)).unwrap_or_else(|_| json.to_owned())
}

/// Whether a server's value is this game's, on the match's keys.
pub fn same(m: &Match, server: &Value) -> bool {
    if m.compare.is_empty() {
        return *server == m.local;
    }
    m.compare
        .iter()
        .all(|k| server.get(k).is_some() && server.get(k) == m.local.get(k))
}

/// A server's status as the server list read it: what it says about each compared field it has, kept by address.
pub fn note(address: &str, status: &Value) {
    let matches = MATCHES.lock().map(|m| m.clone()).unwrap_or_default();
    if matches.is_empty() {
        return;
    }
    let verdicts: Vec<Verdict> = matches
        .iter()
        .filter_map(|m| {
            let server = status.get(&m.key)?;
            Some(Verdict {
                key: m.key.clone(),
                same: same(m, server),
                server: server.clone(),
            })
        })
        .collect();
    if let Ok(mut seen) = SEEN.lock() {
        seen.get_or_insert_with(HashMap::new)
            .insert(address.to_owned(), verdicts);
    }
}

/// What the server at `address` said, as of its last ping.
pub fn verdicts(address: &str) -> Vec<Verdict> {
    SEEN.lock()
        .ok()
        .and_then(|s| s.as_ref().and_then(|s| s.get(address).cloned()))
        .unwrap_or_default()
}

/// A value as a tooltip shows it: `name version` for an object with them, a string as it is, else its JSON.
pub fn describe(value: &Value) -> String {
    let field = |k: &str| value.get(k).and_then(Value::as_str);
    match (field("name"), field("version"), value) {
        (Some(name), Some(version), _) => format!("{name} {version}"),
        (Some(name), None, _) => name.to_owned(),
        (_, _, Value::String(s)) => s.clone(),
        _ => value.to_string(),
    }
}

/// `%s` (and `%1$s`, `%2$s`) of a template filled in order.
pub fn fill(template: &str, args: &[String]) -> String {
    let mut out = template.to_owned();
    for (i, arg) in args.iter().enumerate() {
        out = out.replace(&format!("%{}$s", i + 1), arg);
    }
    for arg in args {
        match out.find("%s") {
            Some(at) => out.replace_range(at..at + 2, arg),
            None => break,
        }
    }
    out
}

/// The tooltip lines for the server at `address`: one block per compared field its status had.
pub fn lines(address: &str) -> Vec<crate::text::Text> {
    let matches = MATCHES.lock().map(|m| m.clone()).unwrap_or_default();
    let mut out = Vec::new();
    for verdict in verdicts(address) {
        let Some(m) = matches.iter().find(|m| m.key == verdict.key) else {
            continue;
        };
        let (key, fallback) = if verdict.same { &m.same } else { &m.different };
        let template = crate::lang::get_or(key, fallback);
        let text = fill(&template, &[describe(&verdict.server), describe(&m.local)]);
        out.extend(text.split('\n').map(crate::text::Text::legacy));
    }
    out
}

#[cfg(test)]
mod tests {
    use super::*;
    use serde_json::json;

    fn modpack() -> Match {
        Match {
            key: "betterStatus".into(),
            local: json!({ "name": "Pack", "version": "1.2", "isMetaData": false }),
            compare: vec!["name".into(), "version".into()],
            same: ("x.same".into(), "Server: %s\nYou: %s".into()),
            different: ("x.different".into(), "Not the same\nServer: %s\nYou: %s".into()),
        }
    }

    // One test for the statics: tests run in parallel.
    #[test]
    fn extra_fields_go_out_and_compared_fields_are_kept_by_address() {
        let status = r#"{"description":"A world","version":{"name":"26.3","protocol":1}}"#;
        assert_eq!(with_extra(status), status, "nothing to add");
        set_extra(vec![("betterStatus".into(), json!({ "name": "Pack", "version": "1.2" }))]);
        let out: Value = serde_json::from_str(&with_extra(status)).unwrap();
        assert_eq!(out["betterStatus"]["name"], "Pack");
        assert_eq!(out["description"], "A world", "the status's own fields stay");
        assert_eq!(with_extra("[1]"), "[1]", "not an object");
        set_extra(Vec::new());

        set_matches(vec![modpack()]);
        note("a.example", &json!({ "betterStatus": { "name": "Pack", "version": "1.2", "isMetaData": true } }));
        note("b.example", &json!({ "betterStatus": { "name": "Pack", "version": "1.3" } }));
        note("c.example", &json!({ "description": "no field" }));
        assert!(verdicts("a.example")[0].same, "isMetaData isn't compared");
        assert!(!verdicts("b.example")[0].same);
        assert!(verdicts("c.example").is_empty());
        assert!(verdicts("never.pinged").is_empty());
        set_matches(Vec::new());
        assert!(verdicts("a.example").is_empty(), "new matches forget what servers said");
        note("a.example", &json!({ "betterStatus": {} }));
        assert!(verdicts("a.example").is_empty(), "nothing compared");
    }

    #[test]
    fn values_compare_on_their_keys_and_read_as_name_and_version() {
        let m = modpack();
        assert!(same(&m, &json!({ "name": "Pack", "version": "1.2" })));
        assert!(!same(&m, &json!({ "name": "Pack" })), "a missing key differs");
        let whole = Match { compare: Vec::new(), local: json!("v1"), ..modpack() };
        assert!(same(&whole, &json!("v1")) && !same(&whole, &json!("v2")));
        assert_eq!(describe(&json!({ "name": "Pack", "version": "1.2" })), "Pack 1.2");
        assert_eq!(describe(&json!({ "name": "Pack" })), "Pack");
        assert_eq!(describe(&json!("text")), "text");
        assert_eq!(describe(&json!(3)), "3");
        assert_eq!(fill("Server: %s / You: %s", &["A".into(), "B".into()]), "Server: A / You: B");
        assert_eq!(fill("%2$s then %1$s", &["A".into(), "B".into()]), "B then A");
        assert_eq!(fill("no args", &["A".into()]), "no args");
    }
}
