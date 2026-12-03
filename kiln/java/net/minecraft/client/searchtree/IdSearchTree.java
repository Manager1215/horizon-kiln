package net.minecraft.client.searchtree;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;
import java.util.stream.Stream;
import net.minecraft.resources.Identifier;

/**
 * Kiln's stand-in for {@code IdSearchTree}: things found by their ids (D-324). A query with a colon matches the
 * namespace by its start and the path by its start, one without matches a path's start or a word in it after
 * {@code _} or {@code /}, as the game's. Kiln looks through the list each time (no suffix arrays), in its order.
 */
public class IdSearchTree<T> implements SearchTree<T> {
    protected final List<T> contents;
    private final Function<T, Stream<Identifier>> ids;

    public IdSearchTree(Function<T, Stream<Identifier>> ids, List<T> contents) {
        this.ids = ids;
        this.contents = contents == null ? List.of() : List.copyOf(contents);
    }

    protected IdSearchTree() {
        this(t -> Stream.empty(), List.of());
    }

    @Override
    public List<T> search(String query) {
        String q = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        List<T> found = new ArrayList<>();
        for (T t : contents) {
            if (kiln$matches(t, q)) {
                found.add(t);
            }
        }
        return found;
    }

    /** Kiln's own: whether one of {@code t}'s ids matches {@code q} (lower case). */
    protected boolean kiln$matches(T t, String q) {
        return ids.apply(t).anyMatch(id -> idMatches(id, q));
    }

    private static boolean idMatches(Identifier id, String q) {
        int colon = q.indexOf(':');
        if (colon >= 0) {
            return id.getNamespace().startsWith(q.substring(0, colon)) && id.getPath().startsWith(q.substring(colon + 1));
        }
        String path = id.getPath();
        if (path.startsWith(q)) {
            return true;
        }
        for (int i = 0; i < path.length(); i++) {
            char c = path.charAt(i);
            if ((c == '_' || c == '/') && path.startsWith(q, i + 1)) {
                return true;
            }
        }
        return false;
    }
}
