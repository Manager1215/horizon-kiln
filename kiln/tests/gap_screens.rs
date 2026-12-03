// horizon-gaps' `screens` module's own state (D-306), as the game's hooks and Kiln use it: a widget taken away and
// given back, and the text fields' word rule from a mod's tables (asked once per text, answered once it is there,
// the game's own rule before). The module is std only, so its source is included here as it is.

#[path = "../../gaps/screens/gap_screens.rs"]
mod gap_screens;

use gap_screens as gap;

// One test: the module's state is the process's, as in the game.
#[test]
fn widgets_and_the_word_rule_from_a_mods_tables() {
    // Widgets: the recipe book taken away, then back.
    assert!(!gap::hidden("recipe_book"));
    gap::hide("recipe_book", true);
    assert!(gap::hidden("recipe_book"));
    gap::hide("recipe_book", false);
    assert!(!gap::hidden("recipe_book"));
    assert!(gap::WIDGETS.contains(&"recipe_book"));

    // No rule given: the game's own answers and nothing is asked.
    assert_eq!(gap::word("abc_def", -1, 7), None);
    gap::seen("abc_def");
    assert!(gap::take_wanted().is_empty());

    // A mod gives a rule: the first move on a text asks its table (the game's rule answers it), once.
    gap::set_word_rule(true);
    assert!(gap::word_rule());
    assert_eq!(gap::word("abc_def", -1, 7), None);
    assert_eq!(gap::word("abc_def", -1, 7), None);
    assert_eq!(gap::take_wanted(), vec!["abc_def".to_owned()]);
    assert!(gap::take_wanted().is_empty(), "asked once");

    // The mod's table: "abc", "_" and "def" are words of their own. Left of each position, right of each position.
    //   a b c _ d e f
    //  0 1 2 3 4 5 6 7
    let left = vec![0, 0, 0, 0, 3, 4, 4, 4];
    let right = vec![3, 3, 3, 4, 7, 7, 7, 7];
    assert!(gap::set_words("abc_def", left, right));
    assert_eq!(
        gap::word("abc_def", -1, 7),
        Some(4),
        "Ctrl+Left from the end stops after the underscore"
    );
    assert_eq!(
        gap::word("abc_def", -2, 7),
        Some(3),
        "two words: the table stepped twice"
    );
    assert_eq!(gap::word("abc_def", 1, 0), Some(3));
    assert_eq!(
        gap::word("abc_def", 1, 99),
        Some(7),
        "a position past the end is the end"
    );
    // A table of another length is refused, and so is a position past the text.
    assert!(!gap::set_words("abc", vec![0, 0], vec![3, 3]));
    assert!(!gap::set_words("ab", vec![0, 0, 9], vec![2, 2, 2]));

    // Typing seen: a new text is asked for before any word move; a known one isn't.
    gap::seen("abc_def");
    gap::seen("abc_defg");
    gap::seen("");
    assert_eq!(gap::take_wanted(), vec!["abc_defg".to_owned()]);

    // Only the last few texts are kept; the one used last stays.
    for i in 0..20 {
        let text = format!("t{i}");
        let n = text.chars().count();
        assert!(gap::set_words(&text, vec![0; n + 1], vec![n; n + 1]));
        assert_eq!(
            gap::word("abc_def", -1, 7),
            Some(4),
            "kept while in use ({i})"
        );
    }
    assert_eq!(gap::word("t0", 1, 0), None, "the oldest went");

    // The rule withdrawn: the game's own again, the tables gone.
    gap::set_word_rule(false);
    assert_eq!(gap::word("abc_def", -1, 7), None);
    gap::set_word_rule(true);
    assert_eq!(
        gap::word("abc_def", -1, 7),
        None,
        "no table kept from before"
    );
    gap::set_word_rule(false);
}
