package net.minecraft.advancements;

import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Kiln's stand-in for {@code AdvancementNode}: an advancement in the tree, its parent and children, and where its
 * tab draws it ({@link AdvancementTree} lays the tree out, D-333).
 */
public class AdvancementNode {
    private final AdvancementHolder holder;
    private final AdvancementNode parent;
    private final Set<AdvancementNode> children = new LinkedHashSet<>();
    private float x;
    private float y;

    public AdvancementNode(AdvancementHolder holder, AdvancementNode parent) {
        this.holder = holder;
        this.parent = parent;
    }

    protected AdvancementNode() {
        this(null, null);
    }

    public Advancement advancement() {
        return holder.value();
    }

    public AdvancementHolder holder() {
        return holder;
    }

    public AdvancementNode parent() {
        return parent;
    }

    public AdvancementNode root() {
        AdvancementNode node = this;
        while (node.parent != null) {
            node = node.parent;
        }
        return node;
    }

    public Iterable<AdvancementNode> children() {
        return children;
    }

    public void addChild(AdvancementNode child) {
        children.add(child);
    }

    /** Its column in its tab (its depth below the root with a display). */
    public float x() {
        return x;
    }

    /** Its row in its tab. */
    public float y() {
        return y;
    }

    /** Kiln's own: where {@link AdvancementTree}'s layout puts it. */
    void kiln$place(float x, float y) {
        this.x = x;
        this.y = y;
    }

    @Override
    public boolean equals(Object o) {
        return this == o || o instanceof AdvancementNode n && holder.equals(n.holder);
    }

    @Override
    public int hashCode() {
        return holder.hashCode();
    }

    @Override
    public String toString() {
        return "AdvancementNode " + holder;
    }
}
