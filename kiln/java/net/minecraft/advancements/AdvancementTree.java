package net.minecraft.advancements;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.resources.Identifier;

/**
 * Kiln's stand-in for {@code AdvancementTree}: the world's advancements as the game sent them (D-333), each under its
 * parent, the ones with no parent the roots (a tab each). Each root's tree with a display is laid out as it is added
 * (Kiln's own layout: a leaf takes the next row, a parent sits between its first and last child, one column a level).
 */
public class AdvancementTree {
    private final Map<Identifier, AdvancementNode> nodes = new LinkedHashMap<>();
    private final Set<AdvancementNode> roots = new LinkedHashSet<>();
    private final Set<AdvancementNode> tasks = new LinkedHashSet<>();

    public AdvancementTree() {}

    /** Adds {@code holders}, each once its parent is in: one whose parent never comes is left out. */
    public void addAll(Iterable<AdvancementHolder> holders) {
        List<AdvancementHolder> left = new ArrayList<>();
        holders.forEach(left::add);
        boolean added = true;
        while (!left.isEmpty() && added) {
            added = false;
            for (java.util.Iterator<AdvancementHolder> it = left.iterator(); it.hasNext(); ) {
                if (add(it.next())) {
                    it.remove();
                    added = true;
                }
            }
        }
        for (AdvancementNode root : roots) {
            if (root.advancement().display().isPresent()) {
                place(root, 0, new float[1]);
            }
        }
    }

    private boolean add(AdvancementHolder holder) {
        Identifier parentId = holder.value().parent().orElse(null);
        AdvancementNode parent = parentId == null ? null : nodes.get(parentId);
        if (parentId != null && parent == null) {
            return false;
        }
        AdvancementNode node = new AdvancementNode(holder, parent);
        nodes.put(holder.id(), node);
        if (parent == null) {
            roots.add(node);
        } else {
            parent.addChild(node);
            tasks.add(node);
        }
        return true;
    }

    /** Lays {@code node}'s tree out from column {@code depth}; {@code next} holds the next free row. */
    private static void place(AdvancementNode node, int depth, float[] next) {
        List<AdvancementNode> shown = new ArrayList<>();
        for (AdvancementNode child : node.children()) {
            if (child.advancement().display().isPresent()) {
                shown.add(child);
            }
        }
        if (shown.isEmpty()) {
            node.kiln$place(depth, next[0]);
            next[0] += 1;
            return;
        }
        for (AdvancementNode child : shown) {
            place(child, depth + 1, next);
        }
        node.kiln$place(depth, (shown.get(0).y() + shown.get(shown.size() - 1).y()) / 2);
    }

    public void clear() {
        nodes.clear();
        roots.clear();
        tasks.clear();
    }

    public Iterable<AdvancementNode> roots() {
        return Collections.unmodifiableSet(roots);
    }

    public Iterable<AdvancementNode> tasks() {
        return Collections.unmodifiableSet(tasks);
    }

    public Collection<AdvancementNode> nodes() {
        return Collections.unmodifiableCollection(nodes.values());
    }

    public AdvancementNode get(Identifier id) {
        return nodes.get(id);
    }

    public AdvancementNode get(AdvancementHolder holder) {
        return holder == null ? null : nodes.get(holder.id());
    }
}
