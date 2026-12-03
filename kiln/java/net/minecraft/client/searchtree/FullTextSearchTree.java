package net.minecraft.client.searchtree;

import java.util.List;
import java.util.Locale;
import java.util.function.Function;
import java.util.stream.Stream;
import net.minecraft.resources.Identifier;

/**
 * Kiln's stand-in for {@code FullTextSearchTree}: things found by their ids ({@link IdSearchTree}) or by a word of
 * their text (their names, tooltips: what {@code texts} gives), the query matching a word's start, as the game's
 * (D-324; Trading Post searches its trades with one).
 */
public class FullTextSearchTree<T> extends IdSearchTree<T> {
    private final Function<T, Stream<String>> texts;

    public FullTextSearchTree(Function<T, Stream<String>> texts, Function<T, Stream<Identifier>> ids, List<T> contents) {
        super(ids, contents);
        this.texts = texts;
    }

    protected FullTextSearchTree() {
        super();
        this.texts = t -> Stream.empty();
    }

    @Override
    protected boolean kiln$matches(T t, String q) {
        if (super.kiln$matches(t, q)) {
            return true;
        }
        if (q.indexOf(':') >= 0) {
            return false;
        }
        return texts.apply(t).anyMatch(text -> {
            String lower = text.toLowerCase(Locale.ROOT);
            if (lower.startsWith(q)) {
                return true;
            }
            for (int i = lower.indexOf(' '); i >= 0; i = lower.indexOf(' ', i + 1)) {
                if (lower.startsWith(q, i + 1)) {
                    return true;
                }
            }
            return false;
        });
    }
}
