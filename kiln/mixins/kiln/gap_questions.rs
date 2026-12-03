// SPDX-License-Identifier: MIT
// horizon-gaps `questions`: the questions Horizon's title screens ask before a world or a pack, answered by a native
// mod. A public child module of `horizon_client_render::pack_screen`; README.md says what Horizon lacks.
use std::path::Path;
use std::sync::Mutex;

/// What a native mod answered about the questions the game asks. `None` leaves a question to Horizon (it asks as the
/// game does); `Some(false)` means the mod's code would not ask it. Never `Some(true)` to ask where Horizon wouldn't:
/// these points only take a question away.
#[derive(Clone, Copy, Debug, Default, PartialEq, Eq)]
pub struct Answers {
    /// `WorldOpenFlows.openWorldCheckWorldStemCompatibility`: opening a world whose generation is experimental asks
    /// for a backup first ("Worlds using Experimental Settings are not supported").
    pub unstable_world: Option<bool>,
    /// `CreateWorldScreen.tryApplyNewDataPacks`: picking data packs that need experimental features asks to confirm.
    pub experimental_packs: Option<bool>,
    /// `TransferableSelectionList.PackEntry.handlePackSelection` (and the entry's "incompatible" label): a pack made
    /// for another game version asks to confirm before it is selected.
    pub incompatible_pack: Option<bool>,
}

static ANSWERS: Mutex<Answers> = Mutex::new(Answers {
    unstable_world: None,
    experimental_packs: None,
    incompatible_pack: None,
});

/// The answers a native mod gives; each later call replaces them all.
pub fn set(answers: Answers) {
    if let Ok(mut a) = ANSWERS.lock() {
        *a = answers;
    }
}

pub fn answers() -> Answers {
    ANSWERS.lock().map(|a| *a).unwrap_or_default()
}

/// Whether the question is still asked: Horizon's own `asks`, unless a native mod answered that it isn't.
pub fn asks(horizon_asks: bool, answer: Option<bool>) -> bool {
    horizon_asks && answer != Some(false)
}

/// The answers as a JSON object of booleans (`unstable_world`, `experimental_packs`, `incompatible_pack`), a key
/// left out or not a boolean for none. A native mod that computes them elsewhere (another process) hands them over so.
pub fn parse(json: &str) -> Answers {
    let Ok(v) = serde_json::from_str::<serde_json::Value>(json) else {
        return Answers::default();
    };
    let get = |key: &str| v.get(key).and_then(serde_json::Value::as_bool);
    Answers {
        unstable_world: get("unstable_world"),
        experimental_packs: get("experimental_packs"),
        incompatible_pack: get("incompatible_pack"),
    }
}

/// `parse` of a file; `Answers::default()` when it can't be read.
pub fn read(file: &Path) -> Answers {
    std::fs::read_to_string(file)
        .map(|json| parse(&json))
        .unwrap_or_default()
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn an_answer_only_takes_a_question_away() {
        assert!(asks(true, None));
        assert!(!asks(true, Some(false)));
        assert!(asks(true, Some(true)));
        assert!(!asks(false, Some(true)), "never asks where Horizon wouldn't");
        assert!(!asks(false, None));
    }

    #[test]
    fn answers_read_from_json_keep_what_they_dont_say_as_none() {
        let a = parse(r#"{"unstable_world": false, "incompatible_pack": true, "experimental_packs": "no"}"#);
        assert_eq!(
            a,
            Answers {
                unstable_world: Some(false),
                experimental_packs: None,
                incompatible_pack: Some(true),
            }
        );
        assert_eq!(parse("not json"), Answers::default());
        assert_eq!(read(Path::new("/nonexistent/gap-questions.json")), Answers::default());
    }

    #[test]
    fn set_answers_are_read_back() {
        let a = Answers {
            unstable_world: Some(false),
            ..Answers::default()
        };
        set(a);
        assert_eq!(answers(), a);
        set(Answers::default());
        assert_eq!(answers(), Answers::default());
    }
}
